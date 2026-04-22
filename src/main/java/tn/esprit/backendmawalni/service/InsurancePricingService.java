package tn.esprit.backendmawalni.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * DSO4 — Credit Insurance Pricing Service
 * Delegates to the FastAPI ML microservice (bo4_regression_model + bo4_classification_model).
 * Falls back to rule-based scoring if the service is unavailable.
 */
@Service
public class InsurancePricingService {

    @Value("${ml.service.url:http://localhost:8000}")
    private String mlServiceUrl;

    private static final double MIN_RATE = 0.10;
    private static final double MAX_RATE = 2.00;

    private final HttpClient   httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    // ── DTOs ──────────────────────────────────────────────────────────────────

    public static class InsuranceProfile {
        public double  loanAmount;
        public int     durationMonths;
        public double  salary;
        public int     age;
        public boolean isMarried;
        public int     numberOfChildren;
        public boolean isOwner;
        public double  interestRate;
        public double  avgDebtRatio;
    }

    public static class PricingResult {
        public double premiumRate;
        public double monthlyPremium;
        public double annualPremium;
        public String riskLevel;
        public String riskExplanation;
        public String source;
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public PricingResult price(InsuranceProfile p) {
        try {
            return callFastApi(p);
        } catch (Exception e) {
            System.err.println("[InsurancePricing] FastAPI call failed: " + e.getMessage() + " — using rule-based fallback.");
            return priceRuleBased(p);
        }
    }

    // ── FastAPI call ──────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private PricingResult callFastApi(InsuranceProfile p) throws Exception {
        double loanToSalary   = p.salary > 0 ? p.loanAmount / p.salary : 99.0;
        double loanToCoverage = p.loanAmount > 0 ? p.loanAmount / p.loanAmount : 1.0; // coverage = loanAmount
        double monthly        = p.loanAmount / Math.max(1, p.durationMonths);
        double income         = p.salary + Math.max(0, p.salary * 0.3);
        double dscr           = monthly > 0 ? Math.round(income / monthly * 100.0) / 100.0 : 10.0;
        double familyBurden   = p.numberOfChildren + (p.isMarried ? 1 : 0);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("coverage_amount",    p.loanAmount);
        body.put("insurance_duration", p.durationMonths);
        body.put("salary",             p.salary);
        body.put("family_burden",      familyBurden);
        body.put("is_owner",           p.isOwner);
        body.put("is_married",         p.isMarried);
        body.put("risk_map",           0.5);
        body.put("risk_score",         50.0);
        body.put("credit_score",       600.0);
        body.put("debt_ratio",         p.avgDebtRatio);
        body.put("location_risk",      0.5);
        body.put("sector_risk",        0.5);
        body.put("avg_cash_flow",      p.salary * 0.3);
        body.put("min_cash_flow",      p.salary * 0.15);
        body.put("avg_debt_ratio",     p.avgDebtRatio);
        body.put("cash_flow_stability",1.5);
        body.put("avg_revenue",        p.salary);
        body.put("avg_expenses",       p.salary * 0.6);
        body.put("avg_loan_amount",    p.loanAmount);
        body.put("avg_interest",       p.interestRate);
        body.put("avg_duration",       (double) p.durationMonths);
        body.put("total_borrowed",     p.loanAmount);
        body.put("loan_amount",        p.loanAmount);
        body.put("loan_interest_rate", p.interestRate);
        body.put("loan_duration",      p.durationMonths);
        body.put("loan_to_salary",     loanToSalary);
        body.put("loan_to_coverage",   loanToCoverage);
        body.put("dscr",               dscr);

        String json = mapper.writeValueAsString(body);

        // Use HttpURLConnection for better FastAPI compatibility
        java.net.URL url = new java.net.URL(mlServiceUrl + "/insurance-pricing");
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Accept", "application/json");
        byte[] jsonBytes = json.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        conn.setRequestProperty("Content-Length", String.valueOf(jsonBytes.length));
        try (java.io.OutputStream os = conn.getOutputStream()) { os.write(jsonBytes); os.flush(); }

        int status = conn.getResponseCode();
        String responseBody;
        try (java.io.InputStream is = status == 200 ? conn.getInputStream() : conn.getErrorStream();
             java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(is, java.nio.charset.StandardCharsets.UTF_8))) {
            responseBody = br.lines().collect(java.util.stream.Collectors.joining());
        }
        if (status != 200)
            throw new RuntimeException("FastAPI returned HTTP " + status + " — body: " + responseBody);

        Map<String, Object> result = mapper.readValue(responseBody, Map.class);

        PricingResult pr = new PricingResult();
        pr.premiumRate    = toDouble(result.get("premiumRate"));
        pr.monthlyPremium = toDouble(result.get("monthlyPremium"));
        pr.annualPremium  = toDouble(result.get("annualPremium"));
        pr.riskLevel      = (String) result.getOrDefault("riskLevel", "MEDIUM");
        pr.riskExplanation = (String) result.getOrDefault("riskExplanation", "Standard risk profile");
        pr.source         = (String) result.getOrDefault("source", "bo4-gradient-boosting");
        return pr;
    }

    // ── Rule-based fallback ───────────────────────────────────────────────────

    private PricingResult priceRuleBased(InsuranceProfile p) {
        double score = 0.0;
        if (p.age < 25) score += 0.05; else if (p.age < 35) score += 0.10;
        else if (p.age < 45) score += 0.20; else if (p.age < 55) score += 0.35;
        else if (p.age < 65) score += 0.55; else score += 0.80;

        double lta = p.salary > 0 ? p.loanAmount / (p.salary * 12) : 3.0;
        if (lta < 0.5) score += 0.05; else if (lta < 1.0) score += 0.10;
        else if (lta < 2.0) score += 0.20; else if (lta < 3.0) score += 0.30; else score += 0.45;

        if (p.avgDebtRatio < 0.25) score += 0.05; else if (p.avgDebtRatio < 0.35) score += 0.10;
        else if (p.avgDebtRatio < 0.45) score += 0.20; else score += 0.35;

        if (p.durationMonths <= 12) score += 0.05; else if (p.durationMonths <= 24) score += 0.10;
        else if (p.durationMonths <= 36) score += 0.15; else score += 0.25;

        int burden = p.numberOfChildren + (p.isMarried ? 1 : 0);
        score += Math.min(0.20, burden * 0.04);
        if (p.isOwner) score -= 0.05;
        if (p.interestRate > 15) score += 0.10; else if (p.interestRate > 12) score += 0.05;

        double rate = MIN_RATE + (score / 2.0) * (MAX_RATE - MIN_RATE);
        rate = Math.max(MIN_RATE, Math.min(MAX_RATE, Math.round(rate * 100.0) / 100.0));

        PricingResult r = new PricingResult();
        r.premiumRate    = rate;
        r.monthlyPremium = Math.round(p.loanAmount * rate / 100.0 * 100.0) / 100.0;
        r.annualPremium  = Math.round(r.monthlyPremium * 12 * 100.0) / 100.0;
        r.source         = "rule-based";
        if (rate < 0.30) { r.riskLevel = "LOW";    r.riskExplanation = "Low-risk profile — favorable premium rate"; }
        else if (rate < 0.70) { r.riskLevel = "MEDIUM"; r.riskExplanation = "Moderate risk profile — standard premium rate"; }
        else { r.riskLevel = "HIGH"; r.riskExplanation = "Higher-risk profile — elevated premium rate"; }
        return r;
    }

    private double toDouble(Object v) {
        if (v instanceof Number) return ((Number) v).doubleValue();
        return 0.0;
    }
}
