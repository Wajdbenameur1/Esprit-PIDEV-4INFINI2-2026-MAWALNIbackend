package tn.esprit.backendmawalni.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.FinancialReportDTO;
import tn.esprit.backendmawalni.entities.*;
import tn.esprit.backendmawalni.repository.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * ════════════════════════════════════════════════════════════════════
 *  MOTEUR D'ANALYSE FINANCIÈRE
 * ════════════════════════════════════════════════════════════════════
 *
 *  Sources de données utilisées :
 *   • FinancialSnapshot  : totalRevenue, totalExpenses, cashFlow, debtRatio, snapshotDate
 *   • Project.dynamicFields (JSON) : guarantorSalary, calculatedMaxAmount,
 *                                    monthlyPayment, durationMonths (stockés lors du submit)
 *   • Revenue[]  : source, amount, recurring, date
 *   • Expenses[] : category, amount, recurring, date
 *
 * ────────────────────────────────────────────────────────────────────
 *  FORMULES MÉTIER
 * ────────────────────────────────────────────────────────────────────
 *
 *  1. cashFlow             = totalRevenue − totalExpenses
 *  2. debtRatio (%)        = (mensualité / revenu_mensuel) × 100          [seuil 33%]
 *  3. coverageRatio        = revenu_mensuel / mensualité                  [objectif ≥ 3×]
 *  4. savingsRate (%)      = (cashFlow / totalRevenue) × 100              [objectif ≥ 20%]
 *  5. expenseRatio (%)     = (totalExpenses / totalRevenue) × 100
 *  6. burnRate             = totalExpenses / nbMoisPériode
 *  7. runway (mois)        = cashFlow / burnRate                          [objectif ≥ 6 mois]
 *  8. remainingCapacity    = (0.33 × revenu_mensuel) − mensualité        [> 0 = marge]
 *  9. guarantorEffort (%)  = (mensualité / salaire_garant) × 100         [seuil 33%]
 * 10. healthScore (0-100)  = score composite pondéré
 * 11. Tableau amortissement: M × [(1+r)^n − (1+r)^k] / [(1+r)^n − 1]
 * 12. Projection 12 mois  : moy_rev − moy_dep − mensualité par mois
 */
@Service
@RequiredArgsConstructor
public class FinancialSnapshotService {

    private final FinancialSnapshotRepository snapshotRepo;
    private final RevenueRepository           revenueRepo;
    private final ExpensesRepository          expensesRepo;
    private final ProjectRepository           projectRepo;
    private final ObjectMapper                objectMapper;

    // ─── Calculer + sauvegarder dans FinancialSnapshot ───────────────────
    public FinancialReportDTO computeAndSave(Long projectId) {
        Project project = requireProject(projectId);
        List<Revenue>  revenues = revenueRepo.findByProject_ProjectId(projectId);
        List<Expenses> expenses = expensesRepo.findByProject_ProjectId(projectId);

        FinancialReportDTO report = buildReport(project, revenues, expenses);

        // Sauvegarder dans l'entité FinancialSnapshot (ses 5 champs calculés)
        FinancialSnapshot snap = new FinancialSnapshot();
        snap.setTotalRevenue(report.getTotalRevenue());
        snap.setTotalExpenses(report.getTotalExpenses());
        snap.setCashFlow(report.getCashFlow());
        snap.setDebtRatio(report.getDebtRatio());
        snap.setSnapshotDate(LocalDate.now());
        snap.setProject(project);
        snap.setUser(project.getUser());
        snapshotRepo.save(snap);

        return report;
    }

    // ─── Calcul temps réel (sans sauvegarde) ─────────────────────────────
    public FinancialReportDTO computeLive(Long projectId) {
        Project project = requireProject(projectId);
        return buildReport(
                project,
                revenueRepo.findByProject_ProjectId(projectId),
                expensesRepo.findByProject_ProjectId(projectId)
        );
    }

    // ─── Historique snapshots bruts ───────────────────────────────────────
    public List<FinancialSnapshot> getHistory(Long projectId) {
        return snapshotRepo.findByProject_ProjectIdOrderBySnapshotDateDesc(projectId);
    }

    // ─── Historique snapshots enrichis ───────────────────────────────────
    public List<FinancialReportDTO> getHistoryEnriched(Long projectId) {
        return snapshotRepo.findByProject_ProjectIdOrderBySnapshotDateDesc(projectId)
                .stream().map(snap -> {
                    FinancialReportDTO dto = new FinancialReportDTO();
                    dto.setSnapshotId(snap.getSnapshotId());
                    dto.setSnapshotDate(snap.getSnapshotDate());
                    dto.setTotalRevenue(snap.getTotalRevenue());
                    dto.setTotalExpenses(snap.getTotalExpenses());
                    dto.setCashFlow(snap.getCashFlow());
                    dto.setDebtRatio(snap.getDebtRatio());
                    if (snap.getProject() != null) {
                        dto.setProjectId(snap.getProject().getProjectId());
                        dto.setProjectName(snap.getProject().getProjectName());
                    }
                    // Recalculer savingsRate et coverageRatio depuis les données stockées
                    if (snap.getTotalRevenue() != null && snap.getTotalRevenue() > 0) {
                        dto.setSavingsRate(r2((snap.getCashFlow() / snap.getTotalRevenue()) * 100));
                    }
                    return dto;
                }).collect(Collectors.toList());
    }

    // ═════════════════════════════════════════════════════════════════════
    //  MOTEUR PRINCIPAL
    // ═════════════════════════════════════════════════════════════════════
    private FinancialReportDTO buildReport(Project project,
                                           List<Revenue> revenues,
                                           List<Expenses> expenses) {
        FinancialReportDTO r = new FinancialReportDTO();

        // ── Contexte projet ───────────────────────────────────────────────
        r.setProjectId(project.getProjectId());
        r.setProjectName(project.getProjectName());
        if (project.getCreditPack() != null) r.setPackName(project.getCreditPack().getName());
        r.setSnapshotDate(LocalDate.now());

        // ── Lire les données financières depuis dynamicFields JSON ─────────
        // Ces champs sont stockés par ProjectService lors de la soumission :
        // { "guarantorSalary": 2000, "monthlyPayment": 450.5,
        //   "calculatedMaxAmount": 36000, "durationMonths": 24, "annualRate": 8.0, ... }
        Map<String, Object> df = parseDynamicFields(project.getDynamicFields());

        double creditMonthly = getDouble(df, "monthlyPayment");
        double creditAmount  = getDouble(df, "calculatedMaxAmount");
        double guarantorSal  = getDouble(df, "guarantorSalary");
        int    creditMonths  = getInt(df, "durationMonths", 24);
        // annualRate stocké en % (ex: 8.0 pour 8%) → convertir en décimal
        double annualRatePct = getDouble(df, "annualRate");
        double annualRate    = annualRatePct > 1 ? annualRatePct / 100.0 : annualRatePct;
        if (annualRate <= 0) annualRate = guessAnnualRate(creditMonths);

        r.setCreditMonthlyPayment(creditMonthly);
        r.setCreditAmount(creditAmount);
        r.setCreditDurationMonths(creditMonths);
        r.setGuarantorSalary(guarantorSal);
        r.setAnnualRate(annualRate);

        // ── 1. Totaux bruts ───────────────────────────────────────────────
        double totalRevenue  = revenues.stream().mapToDouble(Revenue::getAmount).sum();
        double totalExpenses = expenses.stream().mapToDouble(Expenses::getAmount).sum();
        int    periodMonths  = Math.max(1, computePeriodMonths(revenues, expenses));
        double monthlyRev    = totalRevenue  / periodMonths;
        double monthlyExp    = totalExpenses / periodMonths;

        r.setTotalRevenue(r2(totalRevenue));
        r.setTotalExpenses(r2(totalExpenses));
        r.setMonthlyRevenue(r2(monthlyRev));
        r.setMonthlyExpenses(r2(monthlyExp));
        r.setPeriodMonths(periodMonths);

        // ── 2. Cash Flow = revenus − dépenses ────────────────────────────
        double cashFlow = totalRevenue - totalExpenses;
        r.setCashFlow(r2(cashFlow));

        // ── 3. Taux d'endettement = mensualité / rev_mensuel × 100 ───────
        double debtRatio = (creditMonthly > 0 && monthlyRev > 0)
                ? (creditMonthly / monthlyRev) * 100 : 0;
        r.setDebtRatio(r2(debtRatio));

        // ── 4. Couverture mensualité = rev_mensuel / mensualité ───────────
        double coverage = creditMonthly > 0 ? monthlyRev / creditMonthly : 0;
        r.setCoverageRatio(r2(coverage));

        // ── 5. Taux d'épargne = cashFlow / totalRevenue × 100 ────────────
        double savingsRate = totalRevenue > 0 ? (cashFlow / totalRevenue) * 100 : 0;
        r.setSavingsRate(r2(savingsRate));

        // ── 6. Ratio dépenses / revenus ───────────────────────────────────
        r.setExpenseRatio(r2(totalRevenue > 0 ? (totalExpenses / totalRevenue) * 100 : 0));

        // ── 7. Burn rate & Runway ─────────────────────────────────────────
        double burnRate = monthlyExp;
        double runway   = (cashFlow > 0 && burnRate > 0) ? cashFlow / burnRate : 0;
        r.setBurnRate(r2(burnRate));
        r.setRunway(r2(runway));

        // ── 8. Capacité résiduelle = 33%×rev_mensuel − mensualité ────────
        r.setRemainingRepaymentCapacity(r2(0.33 * monthlyRev - creditMonthly));

        // ── 9. Taux d'effort garant = mensualité / salaire_garant × 100 ──
        double guarantorEffort = (creditMonthly > 0 && guarantorSal > 0)
                ? (creditMonthly / guarantorSal) * 100 : 0;
        r.setGuarantorEffortRate(r2(guarantorEffort));

        // ── 10. Capital restant dû estimé (mois écoulés = 0 par défaut) ──
        r.setEstimatedRemainingBalance(r2(
                computeRemainingBalance(creditAmount, annualRate, creditMonths, 0)
        ));

        // ── 11. Tableau d'amortissement complet ───────────────────────────
        r.setAmortizationTable(buildAmortTable(creditAmount, annualRate, creditMonths, creditMonthly));

        // ── 12. Score de santé financière 0–100 ───────────────────────────
        r.setHealthScore(computeHealthScore(debtRatio, savingsRate, coverage, cashFlow));

        // ── 13. Répartition catégories / sources ──────────────────────────
        r.setExpensesByCategory(expenses.stream().collect(
                Collectors.groupingBy(Expenses::getCategory,
                        Collectors.summingDouble(Expenses::getAmount))));
        r.setRevenuesBySource(revenues.stream().collect(
                Collectors.groupingBy(Revenue::getSource,
                        Collectors.summingDouble(Revenue::getAmount))));

        // ── 14. Évolution mensuelle (historique réel) ─────────────────────
        r.setMonthlyEvolution(buildMonthlyEvolution(revenues, expenses));

        // ── 15. Projection cash flow 12 mois ─────────────────────────────
        r.setCashFlowProjection(buildProjection(monthlyRev, monthlyExp, creditMonthly, 12));

        // ── 16. Récurrence ────────────────────────────────────────────────
        double recExp = expenses.stream()
                .filter(e -> Boolean.TRUE.equals(e.getRecurring()))
                .mapToDouble(Expenses::getAmount).sum();
        double recRev = revenues.stream()
                .filter(rv -> Boolean.TRUE.equals(rv.getRecurring()))
                .mapToDouble(Revenue::getAmount).sum();
        r.setRecurringExpenseRatio(r2(totalExpenses > 0 ? recExp / totalExpenses * 100 : 0));
        r.setRecurringRevenueRatio(r2(totalRevenue  > 0 ? recRev / totalRevenue  * 100 : 0));
        r.setRecurringExpenseAmount(r2(recExp));
        r.setRecurringRevenueAmount(r2(recRev));

        // ── 17. Coût total et intérêts crédit ────────────────────────────
        double totalPaid     = creditMonthly * creditMonths;
        double totalInterest = Math.max(0, totalPaid - creditAmount);
        r.setTotalCreditCost(r2(totalPaid));
        r.setTotalInterest(r2(totalInterest));

        // ── 18. Alertes & recommandations ────────────────────────────────
        r.setAlerts(buildAlerts(r));
        r.setRecommendations(buildRecommendations(r));

        return r;
    }

    // ─── Tableau d'amortissement (annuité constante) ──────────────────────
    private List<FinancialReportDTO.AmortRow> buildAmortTable(
            double principal, double annualRate, int months, double monthly) {

        List<FinancialReportDTO.AmortRow> rows = new ArrayList<>();
        if (principal <= 0 || months <= 0) return rows;

        double r = annualRate / 12.0;
        // Recalculer la mensualité si non fournie
        if (monthly <= 0 && r > 0) {
            monthly = principal * (r * Math.pow(1 + r, months)) / (Math.pow(1 + r, months) - 1);
        } else if (monthly <= 0) {
            monthly = principal / months; // sans intérêts
        }

        double balance = principal;
        for (int i = 1; i <= months; i++) {
            double interest = balance * r;
            double capital  = monthly - interest;
            balance         = Math.max(balance - capital, 0);

            FinancialReportDTO.AmortRow row = new FinancialReportDTO.AmortRow();
            row.setMonth(i);
            row.setMonthlyPayment(r2(monthly));
            row.setCapital(r2(capital));
            row.setInterest(r2(interest));
            row.setRemainingBalance(r2(balance));
            rows.add(row);
        }
        return rows;
    }

    // ─── Capital restant dû à l'échéance k ────────────────────────────────
    private double computeRemainingBalance(double P, double annualRate, int n, int k) {
        if (P <= 0 || n <= 0) return 0;
        double r = annualRate / 12.0;
        if (r <= 0) return P * (n - k) / n;
        return P * (Math.pow(1 + r, n) - Math.pow(1 + r, k)) / (Math.pow(1 + r, n) - 1);
    }

    // ─── Évolution mensuelle réelle ────────────────────────────────────────
    private List<FinancialReportDTO.MonthPoint> buildMonthlyEvolution(
            List<Revenue> revenues, List<Expenses> expenses) {

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        Map<String, Double> rm = revenues.stream().filter(rv -> rv.getDate() != null)
                .collect(Collectors.groupingBy(
                        rv -> rv.getDate().format(fmt),
                        Collectors.summingDouble(Revenue::getAmount)));
        Map<String, Double> em = expenses.stream().filter(e -> e.getDate() != null)
                .collect(Collectors.groupingBy(
                        e -> e.getDate().format(fmt),
                        Collectors.summingDouble(Expenses::getAmount)));

        Set<String> allMonths = new TreeSet<>();
        allMonths.addAll(rm.keySet());
        allMonths.addAll(em.keySet());

        List<FinancialReportDTO.MonthPoint> pts = new ArrayList<>();
        for (String m : allMonths) {
            double rev = rm.getOrDefault(m, 0.0);
            double exp = em.getOrDefault(m, 0.0);
            FinancialReportDTO.MonthPoint p = new FinancialReportDTO.MonthPoint();
            p.setMonth(m);
            p.setRevenue(r2(rev));
            p.setExpenses(r2(exp));
            p.setCashFlow(r2(rev - exp));
            pts.add(p);
        }
        return pts;
    }

    // ─── Projection 12 mois ───────────────────────────────────────────────
    private List<FinancialReportDTO.MonthPoint> buildProjection(
            double avgRev, double avgExp, double creditMonthly, int months) {

        List<FinancialReportDTO.MonthPoint> pts = new ArrayList<>();
        LocalDate base = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");

        for (int i = 1; i <= months; i++) {
            FinancialReportDTO.MonthPoint p = new FinancialReportDTO.MonthPoint();
            p.setMonth(base.plusMonths(i).format(fmt));
            p.setRevenue(r2(avgRev));
            p.setExpenses(r2(avgExp + creditMonthly));
            p.setCashFlow(r2(avgRev - avgExp - creditMonthly));
            pts.add(p);
        }
        return pts;
    }

    // ─── Score de santé 0–100 (100 = parfait) ────────────────────────────
    private int computeHealthScore(double debtRatio, double savingsRate,
                                   double coverage, double cashFlow) {
        int score = 100;
        if      (debtRatio > 50) score -= 30;
        else if (debtRatio > 40) score -= 20;
        else if (debtRatio > 33) score -= 10;

        if      (savingsRate < 0)  score -= 25;
        else if (savingsRate < 5)  score -= 15;
        else if (savingsRate < 10) score -= 8;
        else if (savingsRate < 20) score -= 3;

        if      (coverage < 1)   score -= 25;
        else if (coverage < 1.5) score -= 15;
        else if (coverage < 2)   score -= 8;
        else if (coverage < 3)   score -= 3;

        if (cashFlow < 0) score -= 20;

        return Math.max(0, Math.min(100, score));
    }

    // ─── Alertes ─────────────────────────────────────────────────────────
    private List<FinancialReportDTO.Alert> buildAlerts(FinancialReportDTO r) {
        List<FinancialReportDTO.Alert> list = new ArrayList<>();
        if (r.getCashFlow() != null && r.getCashFlow() < 0)
            list.add(alert("CRITICAL", "Cash flow négatif",
                    String.format("Déficit de %.0f DT : les dépenses dépassent les revenus.", Math.abs(r.getCashFlow()))));
        if (r.getDebtRatio() != null && r.getDebtRatio() > 50)
            list.add(alert("CRITICAL", "Surendettement",
                    String.format("Taux d'endettement de %.1f%% — largement au-dessus du seuil bancaire de 33%%.", r.getDebtRatio())));
        else if (r.getDebtRatio() != null && r.getDebtRatio() > 33)
            list.add(alert("WARNING", "Endettement élevé",
                    String.format("Taux de %.1f%% dépasse le seuil prudentiel de 33%%.", r.getDebtRatio())));
        if (r.getCoverageRatio() != null && r.getCoverageRatio() < 1
                && r.getCreditMonthlyPayment() != null && r.getCreditMonthlyPayment() > 0)
            list.add(alert("CRITICAL", "Couverture insuffisante",
                    "Les revenus mensuels ne couvrent pas la mensualité du crédit."));
        if (r.getGuarantorEffortRate() != null && r.getGuarantorEffortRate() > 33)
            list.add(alert("WARNING", "Taux d'effort garant élevé",
                    String.format("Le garant consacre %.1f%% de son salaire au remboursement (max : 33%%).", r.getGuarantorEffortRate())));
        if (r.getRunway() != null && r.getRunway() < 3 && r.getCashFlow() != null && r.getCashFlow() > 0)
            list.add(alert("INFO", "Réserve de trésorerie faible",
                    String.format("%.1f mois de trésorerie disponible. Objectif : ≥ 6 mois.", r.getRunway())));
        return list;
    }

    private FinancialReportDTO.Alert alert(String level, String title, String msg) {
        FinancialReportDTO.Alert a = new FinancialReportDTO.Alert();
        a.setLevel(level); a.setTitle(title); a.setMessage(msg);
        return a;
    }

    // ─── Recommandations ─────────────────────────────────────────────────
    private List<String> buildRecommendations(FinancialReportDTO r) {
        List<String> list = new ArrayList<>();
        double debt     = r.getDebtRatio()     != null ? r.getDebtRatio()     : 0;
        double savings  = r.getSavingsRate()   != null ? r.getSavingsRate()   : 0;
        double cap      = r.getRemainingRepaymentCapacity() != null ? r.getRemainingRepaymentCapacity() : 0;
        double cf       = r.getCashFlow()      != null ? r.getCashFlow()      : 0;
        double recExp   = r.getRecurringExpenseRatio() != null ? r.getRecurringExpenseRatio() : 0;
        double run      = r.getRunway()        != null ? r.getRunway()        : 0;

        if (debt > 33)
            list.add(String.format("Votre taux d'endettement est de %.1f%%. Envisagez d'allonger la durée du crédit ou d'augmenter les revenus.", debt));
        if (savings < 10)
            list.add(String.format("Taux d'épargne de %.1f%% insuffisant. Ciblez 20%% minimum en réduisant les dépenses non essentielles.", savings));
        if (cap < 0)
            list.add("Votre capacité de remboursement est saturée. Évitez tout nouveau crédit dans l'immédiat.");
        else if (cap > 0 && r.getCreditMonthlyPayment() != null && r.getCreditMonthlyPayment() > 0)
            list.add(String.format("Capacité de remboursement résiduelle de %.0f DT/mois. Une marge existe pour d'éventuels projets complémentaires.", cap));
        if (cf < 0)
            list.add("Cash flow négatif : analysez en priorité vos postes de dépenses les plus importants.");
        if (recExp > 70)
            list.add(String.format("%.0f%% de vos dépenses sont fixes. Cherchez à diversifier pour plus de flexibilité budgétaire.", recExp));
        if (run < 3 && cf > 0)
            list.add("Constituez un fonds d'urgence d'au moins 3 à 6 mois de charges pour absorber les imprévus.");
        if (list.isEmpty())
            list.add("Votre situation financière est saine. Continuez à surveiller vos ratios et à épargner régulièrement.");
        return list;
    }

    // ════════════════════════════════════════════════════════════════════
    //  HELPERS
    // ════════════════════════════════════════════════════════════════════

    /**
     * Parse le JSON stocké dans project.dynamicFields.
     * Contient : guarantorSalary, monthlyPayment, calculatedMaxAmount,
     *            durationMonths, annualRate, effortRate, etc.
     */
    private Map<String, Object> parseDynamicFields(String json) {
        if (json == null || json.isBlank()) return Collections.emptyMap();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            // Ancien format Java toString : {key=val, key2=val2}
            Map<String, Object> map = new LinkedHashMap<>();
            if (json.startsWith("{") && json.endsWith("}")) {
                String content = json.substring(1, json.length() - 1);
                for (String pair : content.split(",")) {
                    int idx = pair.indexOf('=');
                    if (idx > 0) {
                        map.put(pair.substring(0, idx).trim(), pair.substring(idx + 1).trim());
                    }
                }
            }
            return map;
        }
    }

    private double getDouble(Map<String, Object> map, String key) {
        Object v = map.get(key);
        if (v == null) return 0.0;
        try { return Double.parseDouble(v.toString()); }
        catch (NumberFormatException e) { return 0.0; }
    }

    private int getInt(Map<String, Object> map, String key, int defaultVal) {
        Object v = map.get(key);
        if (v == null) return defaultVal;
        try { return (int) Double.parseDouble(v.toString()); }
        catch (NumberFormatException e) { return defaultVal; }
    }

    private int computePeriodMonths(List<Revenue> revenues, List<Expenses> expenses) {
        Optional<LocalDate> minDate = Stream.concat(
                revenues.stream().filter(rv -> rv.getDate() != null).map(Revenue::getDate),
                expenses.stream().filter(e  -> e.getDate()  != null).map(Expenses::getDate)
        ).min(Comparator.naturalOrder());
        return minDate.isEmpty() ? 1
                : (int) Math.max(1, ChronoUnit.MONTHS.between(minDate.get(), LocalDate.now()) + 1);
    }

    /** Taux annuel estimé selon la durée (cohérent avec CreditPackController) */
    private double guessAnnualRate(int months) {
        if (months <= 12) return 0.06;
        if (months <= 24) return 0.08;
        if (months <= 36) return 0.10;
        return 0.12;
    }

    private double r2(double v) { return Math.round(v * 100.0) / 100.0; }

    private Project requireProject(Long id) {
        return projectRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Projet introuvable : " + id));
    }
}