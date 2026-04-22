package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;

import java.util.*;

/**
 * BO3 / DSO3 — Repayment Plan Recommendation Service
 *
 * Reproduit la logique de scoring du notebook Python (cells 226-232).
 * Chaque méthode retourne un score [0-100] basé sur le profil financier du client.
 * Le top-3 est retourné avec probabilité de succès et durée suggérée.
 */
@Service
public class PlanRecommendationService {

    // ── Constantes ─────────────────────────────────────────────────────────────

    private static final Map<String, int[]> DURATION_RANGES = Map.of(
            "CONSTANT_ANNUITY",   new int[]{12, 36},
            "CONSTANT_PRINCIPAL", new int[]{12, 30},
            "DEFERRED",           new int[]{18, 48},
            "IN_FINE",            new int[]{12, 36},
            "EARLY_REPAYMENT",    new int[]{6,  24}
    );

    private static final Map<String, String> PLAN_LABELS = Map.of(
            "CONSTANT_ANNUITY",   "Constant Annuities",
            "CONSTANT_PRINCIPAL", "Constant Principal",
            "DEFERRED",           "Deferred Repayment",
            "IN_FINE",            "In Fine (Bullet)",
            "EARLY_REPAYMENT",    "Early Repayment"
    );

    private static final Map<String, String[]> PLAN_ADVANTAGES = Map.of(
            "CONSTANT_ANNUITY", new String[]{
                    "Fixed monthly payment throughout the loan",
                    "Ideal for salaried employees with stable income",
                    "Easy to plan your monthly budget"
            },
            "CONSTANT_PRINCIPAL", new String[]{
                    "Interest amount decreases every month",
                    "Lower total cost over the loan duration",
                    "Best for profiles with strong repayment capacity"
            },
            "DEFERRED", new String[]{
                    "No repayment during the grace period",
                    "Time to stabilize your finances",
                    "Ideal for projects in the startup phase"
            },
            "IN_FINE", new String[]{
                    "Reduced monthly payments (interest only)",
                    "Full principal repaid at the end",
                    "Suitable for irregular or seasonal income"
            },
            "EARLY_REPAYMENT", new String[]{
                    "Option to repay early without penalty",
                    "Maximum flexibility for financially strong profiles",
                    "Reduces total cost if repaid ahead of schedule"
            }
    );

    // ── DTO interne ──────────────────────────────────────────────────────────────

    public static class ClientProfile {
        public double salary;
        public double avgCashFlow;
        public double minCashFlow;
        public double maxCashFlow;
        public double cashFlowStability;
        public double avgDebtRatio;
        public double loanAmount;
        public double familyBurden;       // nb_enfants + maritalStatus(MARRIED=1)
        public double guarantorRatio;     // guarantor_amount / max_amount
        public int    durationMonths;
        public boolean isOwner;           // housing_status == OWNER
        public boolean isMarried;
    }

    public static class PlanRecommendation {
        public String  method;
        public String  label;
        public double  score;
        public double  successProbability;
        public int     suggestedDuration;
        public int     rank;
        public String  rankLabel;
        public String[] advantages;
    }

    public static class RecommendationResult {
        public List<PlanRecommendation> plans;
        public String                   bestMethod;
        public String                   profileSummary;
    }

    // ── API publique ─────────────────────────────────────────────────────────────

    public RecommendationResult recommend(ClientProfile p) {
        List<String> methods = List.of(
                "CONSTANT_ANNUITY", "CONSTANT_PRINCIPAL",
                "DEFERRED", "IN_FINE", "EARLY_REPAYMENT"
        );

        double dscrApprox = computeDscr(p);
        double loanToSalary = p.salary > 0 ? p.loanAmount / (p.salary * 12) : 99;

        List<PlanRecommendation> scored = new ArrayList<>();
        for (String method : methods) {
            double score = switch (method) {
                case "CONSTANT_ANNUITY"   -> scoreConstantAnnuity(p, dscrApprox, loanToSalary);
                case "CONSTANT_PRINCIPAL" -> scoreConstantPrincipal(p, dscrApprox);
                case "DEFERRED"           -> scoreDeferred(p, dscrApprox);
                case "IN_FINE"            -> scoreInFine(p, dscrApprox);
                case "EARLY_REPAYMENT"    -> scoreEarlyRepayment(p, dscrApprox, loanToSalary);
                default -> 0;
            };
            PlanRecommendation rec = new PlanRecommendation();
            rec.method = method;
            rec.label  = PLAN_LABELS.get(method);
            rec.score  = Math.round(score * 10.0) / 10.0;
            rec.suggestedDuration = suggestDuration(method, p);
            rec.advantages = PLAN_ADVANTAGES.get(method);
            scored.add(rec);
        }

        scored.sort((a, b) -> Double.compare(b.score, a.score));

        // Normaliser en probabilités (softmax simplifié)
        double sum = scored.stream().mapToDouble(r -> r.score).sum();
        if (sum == 0) sum = 1;

        String[] rankLabels = {"Recommended", "Good choice", "Alternative", "Possible", "Less suitable"};
        for (int i = 0; i < scored.size(); i++) {
            PlanRecommendation r = scored.get(i);
            r.rank              = i + 1;
            r.rankLabel         = i < rankLabels.length ? rankLabels[i] : "";
            r.successProbability = Math.round((r.score / sum) * 100 * 10.0) / 10.0;
        }

        RecommendationResult result = new RecommendationResult();
        result.plans         = scored;  // all 5 plans
        result.bestMethod    = scored.get(0).method;
        result.profileSummary = buildProfileSummary(p, dscrApprox);
        return result;
    }

    // ── Scoring functions (from BO3 notebook cell 226) ───────────────────────────

    private double scoreConstantAnnuity(ClientProfile p, double dscr, double loanToAnnual) {
        double s = 0;

        // Salaire dans la plage intermédiaire (max 25)
        s += Math.min(25, (p.salary / 6000.0) * 25);

        // CF positif et stable mais pas excessif (max 20)
        if (p.avgCashFlow >= 500 && p.avgCashFlow <= 4000) {
            s += 20 * (p.avgCashFlow / 4000.0);
        } else if (p.avgCashFlow > 4000) {
            s += 10; // bon mais trop fort pour CA
        } else if (p.avgCashFlow < 0) {
            s -= 15; // CF négatif pénalise CA
        }

        // DSCR intermédiaire 1-4 (max 25)
        if (dscr >= 1 && dscr <= 4) {
            s += 25;
        } else if (dscr > 4) {
            s += 10; // fort DSCR -> plutôt CP
        } else if (dscr < 1) {
            s -= 10;
        }

        // Pas propriétaire → favorise CA (max 15)
        if (!p.isOwner) s += 15;
        else s += 5;

        // Dette modérée (max 15)
        if (p.avgDebtRatio >= 0.2 && p.avgDebtRatio <= 0.5) {
            s += 15;
        } else if (p.avgDebtRatio > 0.5) {
            s -= 5;
        }

        return Math.max(0, Math.min(100, s));
    }

    private double scoreConstantPrincipal(ClientProfile p, double dscr) {
        double s = 0;

        // Salaire élevé (max 25)
        s += Math.min(25, (p.salary / 8000.0) * 25);

        // CF très positif (max 25)
        if (p.avgCashFlow > 4000) s += 25;
        else if (p.avgCashFlow > 2000) s += 15;
        else if (p.avgCashFlow > 0) s += 8;

        // DSCR fort > 4 (max 25)
        if (dscr > 4) s += 25;
        else if (dscr >= 2) s += 12;

        // Propriétaire → favorise CP (max 15)
        if (p.isOwner) s += 15;

        // Dette faible (max 10)
        if (p.avgDebtRatio < 0.3) s += 10;
        else if (p.avgDebtRatio < 0.5) s += 5;

        return Math.max(0, Math.min(100, s));
    }

    private double scoreDeferred(ClientProfile p, double dscr) {
        double s = 0;

        // CF négatif → signal fort DEFERRED (max 35)
        if (p.avgCashFlow < 0) s += 35;
        else if (p.avgCashFlow < 500) s += 20;

        // minCF négatif → autre signal (max 20)
        if (p.minCashFlow < 0) s += 20;

        // DSCR faible < 1.5 (max 20)
        if (dscr < 1.5) s += 20;
        else if (dscr < 2.5) s += 10;

        // Charge familiale élevée (max 15)
        s += Math.min(15, p.familyBurden * 5);

        // Dette élevée (max 10)
        if (p.avgDebtRatio > 0.6) s += 10;
        else if (p.avgDebtRatio > 0.4) s += 5;

        return Math.max(0, Math.min(100, s));
    }

    private double scoreInFine(ClientProfile p, double dscr) {
        double s = 0;

        // Forte variance de CF (saisonnier) → signal IN_FINE (max 30)
        double cfVariance = p.maxCashFlow - p.minCashFlow;
        if (cfVariance > 5000) s += 30;
        else if (cfVariance > 2000) s += 20;

        // CF max élevé (max 25)
        if (p.maxCashFlow > 8000) s += 25;
        else if (p.maxCashFlow > 4000) s += 15;

        // Garant fort (max 20)
        s += Math.min(20, p.guarantorRatio * 20);

        // DSCR modéré (max 15)
        if (dscr >= 1.5 && dscr <= 3.5) s += 15;

        // Pénalité si CF moyen négatif
        if (p.avgCashFlow < 0) s -= 10;

        return Math.max(0, Math.min(100, s));
    }

    private double scoreEarlyRepayment(ClientProfile p, double dscr, double loanToAnnual) {
        double s = 0;

        // Prêt < 15% du revenu annuel (max 35)
        if (loanToAnnual < 0.15) s += 35;
        else if (loanToAnnual < 0.25) s += 20;

        // Surplus mensuel élevé (max 30)
        double surplus = p.avgCashFlow - (p.loanAmount / Math.max(1, p.durationMonths));
        if (surplus > 3000) s += 30;
        else if (surplus > 1000) s += 15;

        // DSCR très fort (max 20)
        if (dscr > 5) s += 20;
        else if (dscr > 3) s += 10;

        // Dette faible (max 15)
        if (p.avgDebtRatio < 0.2) s += 15;

        return Math.max(0, Math.min(100, s));
    }

    // ── Duration suggester (from BO3 notebook cell 228) ───────────────────────

    private int suggestDuration(String method, ClientProfile p) {
        int[] range = DURATION_RANGES.getOrDefault(method, new int[]{12, 36});
        int lo = range[0], hi = range[1];

        double pressure = 0;
        if (p.avgCashFlow < 0)   pressure += 0.35;
        if (p.minCashFlow < 0)   pressure += 0.25;
        pressure += Math.min(0.20, (p.loanAmount / (p.salary * 12 + 1)) / 20.0);
        pressure += Math.min(0.20, p.familyBurden / 8.0);
        pressure = Math.min(pressure, 1.0);

        double raw = lo + pressure * (hi - lo);
        int duration = (int) Math.round(raw / 6.0) * 6;
        return Math.max(lo, Math.min(hi, duration));
    }

    // ── DSCR helper ───────────────────────────────────────────────────────────

    private double computeDscr(ClientProfile p) {
        if (p.durationMonths <= 0) return 0;
        double monthlyInstalment = p.loanAmount / p.durationMonths;
        double monthlyIncome = p.salary + Math.max(0, p.avgCashFlow);
        if (monthlyInstalment == 0) return 10;
        return Math.round((monthlyIncome / monthlyInstalment) * 100) / 100.0;
    }

    // ── Profile summary for UI ─────────────────────────────────────────────────

    private String buildProfileSummary(ClientProfile p, double dscr) {
        if (p.avgCashFlow < 0 || dscr < 1.5)
            return "Profile under financial pressure — deferred repayment recommended";
        if (dscr > 4 || p.isOwner)
            return "Strong profile — constant principal or early repayment plan advisable";
        if (p.maxCashFlow - p.minCashFlow > 5000)
            return "Irregular or seasonal income — In Fine plan may be suitable";
        return "Balanced profile — constant annuities recommended";
    }
}