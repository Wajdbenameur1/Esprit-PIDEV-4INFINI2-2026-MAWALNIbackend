package tn.esprit.backendmawalni.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.FinancialReportDTO;
import tn.esprit.backendmawalni.entities.*;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import tn.esprit.backendmawalni.repository.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * ════════════════════════════════════════════════════════════════════
 *  FINANCIAL ANALYSIS ENGINE
 * ════════════════════════════════════════════════════════════════════
 *
 *  Data sources used:
 *   • FinancialSnapshot  : totalRevenue, totalExpenses, cashFlow, debtRatio, snapshotDate
 *   • Project.dynamicFields (JSON) : guarantorSalary, calculatedMaxAmount,
 *                                    monthlyPayment, durationMonths (stored at submit)
 *   • Revenue[]  : source, amount, recurring, date
 *   • Expenses[] : category, amount, recurring, date
 *
 * ────────────────────────────────────────────────────────────────────
 *  BUSINESS FORMULAS
 * ────────────────────────────────────────────────────────────────────
 *
 *  1. cashFlow             = totalRevenue − totalExpenses
 *  2. debtRatio (%)        = (monthly payment / monthly revenue) × 100   [threshold 33%]
 *  3. coverageRatio        = monthly revenue / monthly payment            [target ≥ 3×]
 *  4. savingsRate (%)      = (cashFlow / totalRevenue) × 100              [target ≥ 20%]
 *  5. expenseRatio (%)     = (totalExpenses / totalRevenue) × 100
 *  6. burnRate             = totalExpenses / nbMonthsPeriod
 *  7. runway (months)      = cashFlow / burnRate                          [target ≥ 6 months]
 *  8. remainingCapacity    = (0.33 × monthly revenue) − monthly payment  [> 0 = margin]
 *  9. guarantorEffort (%)  = (monthly payment / guarantor salary) × 100  [threshold 33%]
 * 10. healthScore (0-100)  = weighted composite score
 * 11. Amortization table   : M × [(1+r)^n − (1+r)^k] / [(1+r)^n − 1]
 * 12. 12-month projection  : avg_rev − avg_exp − monthly payment per month
 */
@Service
@RequiredArgsConstructor
public class FinancialSnapshotService {

    private final FinancialSnapshotRepository snapshotRepo;
    private final RevenueRepository           revenueRepo;
    private final ExpensesRepository          expensesRepo;
    private final ProjectRepository           projectRepo;
    private final MicroloanRepository         microloanRepo;
    private final ObjectMapper                objectMapper;

    // ─── Calculer + sauvegarder dans FinancialSnapshot ───────────────────
    public FinancialReportDTO computeAndSave(Long projectId) {
        Project project = requireProject(projectId);
        List<Revenue>  revenues = revenueRepo.findByProject_ProjectId(projectId);
        List<Expenses> expenses = expensesRepo.findByProject_ProjectId(projectId);

        FinancialReportDTO report = buildReport(project, revenues, expenses);

        // Save in FinancialSnapshot entity (its 5 computed fields)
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

    // ─── Real-time computation (no save) ─────────────────────────────────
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
                    // Recompute savingsRate and coverageRatio from stored data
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

        // ── Read financial data from dynamicFields JSON ───────────────────
        // These fields are stored by ProjectService at submission time:
        // { "guarantorSalary": 2000, "monthlyPayment": 450.5,
        //   "calculatedMaxAmount": 36000, "durationMonths": 24, "annualRate": 8.0, ... }
        Map<String, Object> df = parseDynamicFields(project.getDynamicFields());

        double creditMonthly = getDouble(df, "monthlyPayment");
        double creditAmount  = getDouble(df, "calculatedMaxAmount");
        double guarantorSal  = getDouble(df, "guarantorSalary");
        int    creditMonths  = getInt(df, "durationMonths", 24);
        // annualRate stored as % (e.g. 8.0 for 8%) → convert to decimal
        double annualRatePct = getDouble(df, "annualRate");
        double annualRate    = annualRatePct > 1 ? annualRatePct / 100.0 : annualRatePct;
        if (annualRate <= 0) annualRate = guessAnnualRate(creditMonths);

        // ── Enrich with real Microloan data (DISBURSED or APPROVED for this project) ──
        // Priority: microloan fields override dynamicFields when present,
        // because the microloan holds the admin-approved values (interestRate, durationMonths)
        // and the client-confirmed repayment plan (repaymentMethod).
        // We do NOT modify any existing logic — we only override the credit variables
        // if a matching microloan is found.
        Optional<Microloan> loanOpt = microloanRepo
                .findByProject_ProjectId(project.getProjectId())
                .stream()
                .filter(ml -> ml.getStatus() == LoanStatus.DISBURSED
                        || ml.getStatus() == LoanStatus.APPROVED)
                .findFirst();

        if (loanOpt.isPresent()) {
            Microloan ml = loanOpt.get();
            // Real loan amount (admin-validated)
            if (ml.getAmount() != null && ml.getAmount() > 0)
                creditAmount = ml.getAmount();
            // Real duration chosen by admin
            if (ml.getDurationMonths() != null && ml.getDurationMonths() > 0)
                creditMonths = ml.getDurationMonths();
            // Real interest rate set by admin (stored as % e.g. 11.0)
            if (ml.getInterestRate() != null && ml.getInterestRate() > 0) {
                annualRate = ml.getInterestRate() > 1
                        ? ml.getInterestRate() / 100.0
                        : ml.getInterestRate();
            }
            // Recompute monthly payment from actual loan terms (constant annuity formula)
            double mr = annualRate / 12.0;
            if (mr > 0 && creditMonths > 0) {
                creditMonthly = r2(creditAmount * mr / (1 - Math.pow(1 + mr, -creditMonths)));
            } else if (creditMonths > 0) {
                creditMonthly = r2(creditAmount / creditMonths);
            }
            // Repayment method — store in report for display
            r.setRepaymentMethod(ml.getRepaymentMethod() != null
                    ? ml.getRepaymentMethod().name() : null);
            r.setLoanStatus(ml.getStatus().name());
            r.setLoanId(ml.getLoanId());
        }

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

        // ── 2. Cash Flow = revenues − expenses ───────────────────────────
        double cashFlow = totalRevenue - totalExpenses;
        r.setCashFlow(r2(cashFlow));

        // ── 3. Debt ratio = monthly payment / monthly revenue × 100 ─────
        double debtRatio = (creditMonthly > 0 && monthlyRev > 0)
                ? (creditMonthly / monthlyRev) * 100 : 0;
        r.setDebtRatio(r2(debtRatio));

        // ── 4. Coverage ratio = monthly revenue / monthly payment ────────
        double coverage = creditMonthly > 0 ? monthlyRev / creditMonthly : 0;
        r.setCoverageRatio(r2(coverage));

        // ── 5. Savings rate = cashFlow / totalRevenue × 100 ─────────────
        double savingsRate = totalRevenue > 0 ? (cashFlow / totalRevenue) * 100 : 0;
        r.setSavingsRate(r2(savingsRate));

        // ── 6. Expense / revenue ratio ────────────────────────────────────
        r.setExpenseRatio(r2(totalRevenue > 0 ? (totalExpenses / totalRevenue) * 100 : 0));

        // ── 7. Burn rate & Runway ─────────────────────────────────────────
        double burnRate = monthlyExp;
        double runway   = (cashFlow > 0 && burnRate > 0) ? cashFlow / burnRate : 0;
        r.setBurnRate(r2(burnRate));
        r.setRunway(r2(runway));

        // ── 8. Remaining capacity = 33%×monthly revenue − monthly payment ─
        r.setRemainingRepaymentCapacity(r2(0.33 * monthlyRev - creditMonthly));

        // ── 9. Guarantor effort rate = monthly payment / guarantor salary × 100 ─
        double guarantorEffort = (creditMonthly > 0 && guarantorSal > 0)
                ? (creditMonthly / guarantorSal) * 100 : 0;
        r.setGuarantorEffortRate(r2(guarantorEffort));

        // ── 10. Estimated remaining balance (elapsed months = 0 by default) ─
        r.setEstimatedRemainingBalance(r2(
                computeRemainingBalance(creditAmount, annualRate, creditMonths, 0)
        ));

        // ── 11. Tableau d'amortissement complet ───────────────────────────
        r.setAmortizationTable(buildAmortTable(creditAmount, annualRate, creditMonths, creditMonthly));

        // ── 12. Financial health score 0–100 ─────────────────────────────
        r.setHealthScore(computeHealthScore(debtRatio, savingsRate, coverage, cashFlow));

        // ── 13. Category / source breakdown ──────────────────────────────
        r.setExpensesByCategory(expenses.stream().collect(
                Collectors.groupingBy(Expenses::getCategory,
                        Collectors.summingDouble(Expenses::getAmount))));
        r.setRevenuesBySource(revenues.stream().collect(
                Collectors.groupingBy(Revenue::getSource,
                        Collectors.summingDouble(Revenue::getAmount))));

        // ── 14. Monthly evolution (actual history) ────────────────────────
        r.setMonthlyEvolution(buildMonthlyEvolution(revenues, expenses));

        // ── 15. Projection cash flow 12 mois ─────────────────────────────
        r.setCashFlowProjection(buildProjection(monthlyRev, monthlyExp, creditMonthly, 12));

        // ── 16. Recurrence ────────────────────────────────────────────────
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

        // ── 17. Total credit cost and interest ───────────────────────────
        double totalPaid     = creditMonthly * creditMonths;
        double totalInterest = Math.max(0, totalPaid - creditAmount);
        r.setTotalCreditCost(r2(totalPaid));
        r.setTotalInterest(r2(totalInterest));

        // ── 18. Alertes & recommandations ────────────────────────────────
        r.setAlerts(buildAlerts(r));
        r.setRecommendations(buildRecommendations(r));

        return r;
    }

    // ─── Amortization table (constant annuity) ───────────────────────────
    private List<FinancialReportDTO.AmortRow> buildAmortTable(
            double principal, double annualRate, int months, double monthly) {

        List<FinancialReportDTO.AmortRow> rows = new ArrayList<>();
        if (principal <= 0 || months <= 0) return rows;

        double r = annualRate / 12.0;
        // Recompute monthly payment if not provided
        if (monthly <= 0 && r > 0) {
            monthly = principal * (r * Math.pow(1 + r, months)) / (Math.pow(1 + r, months) - 1);
        } else if (monthly <= 0) {
            monthly = principal / months; // no interest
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

    // ─── Remaining balance at period k ───────────────────────────────────
    private double computeRemainingBalance(double P, double annualRate, int n, int k) {
        if (P <= 0 || n <= 0) return 0;
        double r = annualRate / 12.0;
        if (r <= 0) return P * (n - k) / n;
        return P * (Math.pow(1 + r, n) - Math.pow(1 + r, k)) / (Math.pow(1 + r, n) - 1);
    }

    // ─── Actual monthly evolution ─────────────────────────────────────────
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

    // ─── Health score 0–100 (100 = perfect) ──────────────────────────────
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
            list.add(alert("CRITICAL", "Negative cash flow",
                    String.format("Deficit of %.0f DT: expenses exceed revenues.", Math.abs(r.getCashFlow()))));
        if (r.getDebtRatio() != null && r.getDebtRatio() > 50)
            list.add(alert("CRITICAL", "Over-indebtedness",
                    String.format("Debt ratio of %.1f%% — well above the banking threshold of 33%%.", r.getDebtRatio())));
        else if (r.getDebtRatio() != null && r.getDebtRatio() > 33)
            list.add(alert("WARNING", "High debt ratio",
                    String.format("Ratio of %.1f%% exceeds the prudential threshold of 33%%.", r.getDebtRatio())));
        if (r.getCoverageRatio() != null && r.getCoverageRatio() < 1
                && r.getCreditMonthlyPayment() != null && r.getCreditMonthlyPayment() > 0)
            list.add(alert("CRITICAL", "Insufficient coverage",
                    "Monthly revenues do not cover the credit monthly payment."));
        if (r.getGuarantorEffortRate() != null && r.getGuarantorEffortRate() > 33)
            list.add(alert("WARNING", "High guarantor effort rate",
                    String.format("The guarantor allocates %.1f%% of their salary to repayment (max: 33%%).", r.getGuarantorEffortRate())));
        if (r.getRunway() != null && r.getRunway() < 3 && r.getCashFlow() != null && r.getCashFlow() > 0)
            list.add(alert("INFO", "Low cash reserve",
                    String.format("%.1f months of available cash. Target: ≥ 6 months.", r.getRunway())));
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
            list.add(String.format("Your debt ratio is %.1f%%. Consider extending the credit term or increasing revenues.", debt));
        if (savings < 10)
            list.add(String.format("Savings rate of %.1f%% is insufficient. Target a minimum of 20%% by reducing non-essential expenses.", savings));
        if (cap < 0)
            list.add("Your repayment capacity is saturated. Avoid any new credit for now.");
        else if (cap > 0 && r.getCreditMonthlyPayment() != null && r.getCreditMonthlyPayment() > 0)
            list.add(String.format("Remaining repayment capacity of %.0f DT/month. There is room for potential additional projects.", cap));
        if (cf < 0)
            list.add("Negative cash flow: prioritize reviewing your largest expense categories.");
        if (recExp > 70)
            list.add(String.format("%.0f%% of your expenses are fixed. Look to diversify for greater budget flexibility.", recExp));
        if (run < 3 && cf > 0)
            list.add("Build an emergency fund of at least 3 to 6 months of expenses to absorb unexpected costs.");
        if (list.isEmpty())
            list.add("Your financial situation is healthy. Keep monitoring your ratios and saving regularly.");
        return list;
    }

    // ════════════════════════════════════════════════════════════════════
    //  HELPERS
    // ════════════════════════════════════════════════════════════════════

    /**
     * Parses the JSON stored in project.dynamicFields.
     * Contains: guarantorSalary, monthlyPayment, calculatedMaxAmount,
     *           durationMonths, annualRate, effortRate, etc.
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

    /** Estimated annual rate based on duration (consistent with CreditPackController) */
    private double guessAnnualRate(int months) {
        if (months <= 12) return 0.06;
        if (months <= 24) return 0.08;
        if (months <= 36) return 0.10;
        return 0.12;
    }

    private double r2(double v) { return Math.round(v * 100.0) / 100.0; }

    private Project requireProject(Long id) {
        return projectRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found: " + id));
    }
}