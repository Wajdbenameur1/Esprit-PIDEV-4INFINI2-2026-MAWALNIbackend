package tn.esprit.backendmawalni.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * DSO3 — Repayment Plan Recommendation Service
 * Delegates to the FastAPI ML microservice (bo3_model.joblib).
 * Falls back to rule-based scoring if the service is unavailable.
 */
@Service
public class PlanRecommendationService {

    @Value("${ml.service.url:http://localhost:8000}")
    private String mlServiceUrl;

    private final HttpClient  httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    // ── DTOs ──────────────────────────────────────────────────────────────────

    public static class ClientProfile {
        public double  salary;
        public double  avgCashFlow;
        public double  minCashFlow;
        public double  maxCashFlow;
        public double  cashFlowStability;
        public double  avgDebtRatio;
        public double  loanAmount;
        public double  familyBurden;
        public double  guarantorRatio;
        public int     durationMonths;
        public boolean isOwner;
        public boolean isMarried;
    }

    public static class PlanRecommendation {
        public String   method;
        public String   label;
        public double   score;
        public double   successProbability;
        public int      rank;
        public String   rankLabel;
        public String[] advantages;
    }

    public static class RecommendationResult {
        public List<PlanRecommendation> plans;
        public String                   bestMethod;
        public String                   profileSummary;
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public RecommendationResult recommend(ClientProfile p) {
        try {
            return callFastApi(p);
        } catch (Exception e) {
            System.err.println("[PlanRecommendation] FastAPI call failed: " + e.getMessage() + " — using rule-based fallback.");
            return recommendRuleBased(p);
        }
    }

    // ── FastAPI call ──────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private RecommendationResult callFastApi(ClientProfile p) throws Exception {
        double loanToSalary = p.salary > 0 ? p.loanAmount / p.salary : 99.0;
        double loanToAnnual = p.salary > 0 ? p.loanAmount / (p.salary * 12 + 1) : 99.0;
        double monthly      = p.loanAmount / Math.max(1, p.durationMonths);
        double income       = p.salary + Math.max(0, p.avgCashFlow);
        double dscr         = monthly > 0 ? Math.round(income / monthly * 100.0) / 100.0 : 10.0;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("salary",               p.salary);
        body.put("avg_cash_flow",        p.avgCashFlow);
        body.put("min_cash_flow",        p.minCashFlow);
        body.put("max_cash_flow",        p.maxCashFlow);
        body.put("cash_flow_stability",  p.cashFlowStability);
        body.put("avg_debt_ratio",       p.avgDebtRatio);
        body.put("loan_amount",          p.loanAmount);
        body.put("loan_to_salary_ratio", loanToSalary);
        body.put("loan_to_annual_salary",loanToAnnual);
        body.put("dscr_approx",          dscr);
        body.put("family_burden",        p.familyBurden);
        body.put("guarantor_ratio",      p.guarantorRatio);
        body.put("duration_months",      p.durationMonths);
        body.put("is_owner",             p.isOwner);
        body.put("is_married",           p.isMarried);

        String json = mapper.writeValueAsString(body);
        System.out.println("[PlanRecommendation] Sending to FastAPI: " + json);

        // Use HttpURLConnection instead of HttpClient for better compatibility
        java.net.URL url = new java.net.URL(mlServiceUrl + "/recommend-plan");
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Accept", "application/json");

        byte[] jsonBytes = json.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        conn.setRequestProperty("Content-Length", String.valueOf(jsonBytes.length));

        try (java.io.OutputStream os = conn.getOutputStream()) {
            os.write(jsonBytes);
            os.flush();
        }

        int status = conn.getResponseCode();
        String responseBody;
        try (java.io.InputStream is = status == 200 ? conn.getInputStream() : conn.getErrorStream();
             java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(is, java.nio.charset.StandardCharsets.UTF_8))) {
            responseBody = br.lines().collect(java.util.stream.Collectors.joining());
        }

        if (status != 200)
            throw new RuntimeException("FastAPI returned HTTP " + status + " — body: " + responseBody);

        Map<String, Object> result = mapper.readValue(responseBody, Map.class);
        return parseResult(result);
    }

    @SuppressWarnings("unchecked")
    private RecommendationResult parseResult(Map<String, Object> result) {
        RecommendationResult out = new RecommendationResult();
        out.bestMethod     = (String) result.getOrDefault("bestMethod", "CONSTANT_ANNUITY");
        out.profileSummary = (String) result.getOrDefault("profileSummary", "");

        List<Map<String, Object>> rawPlans = (List<Map<String, Object>>) result.get("plans");
        out.plans = new ArrayList<>();
        if (rawPlans != null) {
            for (Map<String, Object> rp : rawPlans) {
                PlanRecommendation pr = new PlanRecommendation();
                pr.method             = (String) rp.get("method");
                pr.label              = (String) rp.get("label");
                pr.score              = toDouble(rp.get("score"));
                pr.successProbability = toDouble(rp.get("successProbability"));
                pr.rank               = toInt(rp.get("rank"));
                pr.rankLabel          = (String) rp.getOrDefault("rankLabel", "");
                List<String> advList  = (List<String>) rp.get("advantages");
                pr.advantages         = advList != null ? advList.toArray(new String[0]) : new String[0];
                out.plans.add(pr);
            }
        }
        return out;
    }

    // ── Rule-based fallback ───────────────────────────────────────────────────

    private static final Map<String, String> PLAN_LABELS = Map.of(
            "CONSTANT_ANNUITY",   "Constant Annuities",
            "CONSTANT_PRINCIPAL", "Constant Principal",
            "DEFERRED",           "Deferred Repayment",
            "IN_FINE",            "In Fine (Bullet)",
            "EARLY_REPAYMENT",    "Early Repayment"
    );
    private static final Map<String, String[]> PLAN_ADVANTAGES = Map.of(
            "CONSTANT_ANNUITY",   new String[]{"Fixed monthly payment", "Easy to budget", "Most common choice"},
            "CONSTANT_PRINCIPAL", new String[]{"Lower total interest", "Payments decrease over time", "Good if income may grow"},
            "DEFERRED",           new String[]{"3-month grace period", "Time to stabilize finances", "Slightly higher total cost"},
            "IN_FINE",            new String[]{"Very low monthly payments", "Ideal if you expect a lump sum", "Higher total interest"},
            "EARLY_REPAYMENT",    new String[]{"Flexibility to repay early", "No early repayment penalty", "Save on interest"}
    );
    private static final String[] RANK_LABELS = {"Recommended", "Good choice", "Alternative", "Possible", "Less suitable"};

    private RecommendationResult recommendRuleBased(ClientProfile p) {
        double loanToAnnual = p.salary > 0 ? p.loanAmount / (p.salary * 12 + 1) : 99;
        double monthly      = p.loanAmount / Math.max(1, p.durationMonths);
        double income       = p.salary + Math.max(0, p.avgCashFlow);
        double dscr         = monthly > 0 ? income / monthly : 10.0;

        Map<String, Double> scores = new LinkedHashMap<>();
        scores.put("CONSTANT_ANNUITY",   scoreCA(p, dscr, loanToAnnual));
        scores.put("CONSTANT_PRINCIPAL", scoreCP(p, dscr));
        scores.put("DEFERRED",           scoreDeferred(p, dscr));
        scores.put("IN_FINE",            scoreInFine(p, dscr));
        scores.put("EARLY_REPAYMENT",    scoreEarly(p, dscr, loanToAnnual));

        scores.replaceAll((k, v) -> Math.max(5.0, v));
        double sum = scores.values().stream().mapToDouble(Double::doubleValue).sum();

        List<Map.Entry<String, Double>> sorted = new ArrayList<>(scores.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        List<PlanRecommendation> plans = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            String method = sorted.get(i).getKey();
            double pct    = Math.max(1.0, Math.round(sorted.get(i).getValue() / sum * 1000.0) / 10.0);
            PlanRecommendation pr = new PlanRecommendation();
            pr.method             = method;
            pr.label              = PLAN_LABELS.getOrDefault(method, method);
            pr.score              = pct;
            pr.successProbability = pct;
            pr.rank               = i + 1;
            pr.rankLabel          = i < RANK_LABELS.length ? RANK_LABELS[i] : "";
            pr.advantages         = PLAN_ADVANTAGES.getOrDefault(method, new String[]{});
            plans.add(pr);
        }

        RecommendationResult result = new RecommendationResult();
        result.plans          = plans;
        result.bestMethod     = plans.isEmpty() ? "CONSTANT_ANNUITY" : plans.get(0).method;
        result.profileSummary = dscr < 1.5 ? "Profile under financial pressure — deferred repayment recommended"
                : dscr > 4 || p.isOwner ? "Strong profile — constant principal advisable"
                : "Balanced profile — constant annuities recommended";
        return result;
    }

    private double scoreCA(ClientProfile p, double dscr, double lta) {
        double s = Math.min(25, p.salary / 6000.0 * 25);
        if (p.avgCashFlow >= 500 && p.avgCashFlow <= 4000) s += 20 * (p.avgCashFlow / 4000.0);
        else if (p.avgCashFlow > 4000) s += 10;
        else if (p.avgCashFlow < 0) s -= 15;
        if (dscr >= 1 && dscr <= 4) s += 25; else if (dscr > 4) s += 10; else s -= 10;
        if (!p.isOwner) s += 15; else s += 5;
        if (p.avgDebtRatio >= 0.2 && p.avgDebtRatio <= 0.5) s += 15; else if (p.avgDebtRatio > 0.5) s -= 5;
        return Math.max(1, Math.min(100, s));
    }
    private double scoreCP(ClientProfile p, double dscr) {
        double s = Math.min(25, p.salary / 8000.0 * 25);
        if (p.avgCashFlow > 4000) s += 25; else if (p.avgCashFlow > 2000) s += 15; else if (p.avgCashFlow > 0) s += 8;
        if (dscr > 4) s += 25; else if (dscr >= 2) s += 12;
        if (p.isOwner) s += 15;
        if (p.avgDebtRatio < 0.3) s += 10; else if (p.avgDebtRatio < 0.5) s += 5;
        return Math.max(1, Math.min(100, s));
    }
    private double scoreDeferred(ClientProfile p, double dscr) {
        double s = 0;
        if (p.avgCashFlow < 0) s += 35; else if (p.avgCashFlow < 500) s += 20;
        if (p.minCashFlow < 0) s += 20;
        if (dscr < 1.5) s += 20; else if (dscr < 2.5) s += 10;
        s += Math.min(15, p.familyBurden * 5);
        if (p.avgDebtRatio > 0.6) s += 10; else if (p.avgDebtRatio > 0.4) s += 5;
        return Math.max(1, Math.min(100, s));
    }
    private double scoreInFine(ClientProfile p, double dscr) {
        double s = 0, cfVar = p.maxCashFlow - p.minCashFlow;
        if (cfVar > 5000) s += 30; else if (cfVar > 2000) s += 20;
        if (p.maxCashFlow > 8000) s += 25; else if (p.maxCashFlow > 4000) s += 15;
        s += Math.min(20, p.guarantorRatio * 20);
        if (dscr >= 1.5 && dscr <= 3.5) s += 15;
        if (p.avgCashFlow < 0) s -= 10;
        return Math.max(1, Math.min(100, s));
    }
    private double scoreEarly(ClientProfile p, double dscr, double lta) {
        double s = 0;
        if (lta < 0.15) s += 35; else if (lta < 0.25) s += 20;
        double surplus = p.avgCashFlow - (p.loanAmount / Math.max(1, p.durationMonths));
        if (surplus > 3000) s += 30; else if (surplus > 1000) s += 15;
        if (dscr > 5) s += 20; else if (dscr > 3) s += 10;
        if (p.avgDebtRatio < 0.2) s += 15;
        return Math.max(1, Math.min(100, s));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private double toDouble(Object v) {
        if (v instanceof Number) return ((Number) v).doubleValue();
        return 0.0;
    }
    private int toInt(Object v) {
        if (v instanceof Number) return ((Number) v).intValue();
        return 0;
    }
}
