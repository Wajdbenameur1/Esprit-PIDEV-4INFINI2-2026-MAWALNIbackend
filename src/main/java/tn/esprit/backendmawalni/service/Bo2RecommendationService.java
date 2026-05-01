package tn.esprit.backendmawalni.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Calls the BO2 FastAPI microservice (port 8002) for service recommendations.
 * Uses K-Means clustering + collaborative filtering.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class Bo2RecommendationService {

    @Value("${bo2.api.url:http://localhost:8002}")
    private String bo2ApiUrl;

    private final ObjectMapper objectMapper;

    public static class RecommendRequest {
        public double salary              = 0.0;
        public double avg_cash_flow       = 0.0;
        public double min_cash_flow       = 0.0;
        public double max_cash_flow       = 0.0;
        public double cash_flow_stability = 1.5;
        public double avg_debt_ratio      = 0.35;
        public double loan_amount         = 0.0;
        public double loan_to_salary_ratio = 0.0;
        public double dscr_approx         = 1.0;
        public double family_burden       = 0.0;
        public double guarantor_ratio     = 0.5;
        public int    duration_months     = 12;
        public int    top_n               = 5;
    }

    public static class ServiceRecommendation {
        public int    service_id;
        public String name;
        public String category;
        public String service_type;
        public double price;
    }

    public static class RecommendResult {
        public int                       cluster;
        public List<ServiceRecommendation> recommendations;
        public int                       top_n;
    }

    /**
     * Get service recommendations for a client profile.
     * Falls back to empty list if BO2 service is unavailable.
     */
    @SuppressWarnings("unchecked")
    public RecommendResult recommend(RecommendRequest req) {
        try {
            String json = objectMapper.writeValueAsString(req);

            URL url = new URL(bo2ApiUrl + "/recommend");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);
            conn.setRequestProperty("Content-Length", String.valueOf(jsonBytes.length));

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBytes);
                os.flush();
            }

            int status = conn.getResponseCode();
            String responseBody;
            try (InputStream is = status == 200 ? conn.getInputStream() : conn.getErrorStream();
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                responseBody = br.lines().collect(java.util.stream.Collectors.joining());
            }

            if (status != 200) {
                log.warn("[BO2] FastAPI returned HTTP {} — body: {}", status, responseBody);
                return emptyResult();
            }

            Map<String, Object> raw = objectMapper.readValue(responseBody, Map.class);
            RecommendResult result = new RecommendResult();
            result.cluster = ((Number) raw.getOrDefault("cluster", 0)).intValue();
            result.top_n   = ((Number) raw.getOrDefault("top_n", 0)).intValue();
            result.recommendations = new ArrayList<>();

            List<Map<String, Object>> recs = (List<Map<String, Object>>) raw.get("recommendations");
            if (recs != null) {
                for (Map<String, Object> r : recs) {
                    ServiceRecommendation sr = new ServiceRecommendation();
                    sr.service_id   = ((Number) r.getOrDefault("service_id", 0)).intValue();
                    sr.name         = (String) r.getOrDefault("name", "");
                    sr.category     = (String) r.getOrDefault("category", "");
                    sr.service_type = (String) r.getOrDefault("service_type", "");
                    sr.price        = ((Number) r.getOrDefault("price", 0.0)).doubleValue();
                    result.recommendations.add(sr);
                }
            }
            return result;

        } catch (Exception e) {
            log.warn("[BO2] Service unavailable ({}), returning empty recommendations.", e.getMessage());
            return emptyResult();
        }
    }

    private RecommendResult emptyResult() {
        RecommendResult r = new RecommendResult();
        r.cluster         = -1;
        r.top_n           = 0;
        r.recommendations = Collections.emptyList();
        return r;
    }
}
