package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.UserRepository;

import javax.net.ssl.SSLContext;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/payment/paymee")
@RequiredArgsConstructor
public class PaymeePaymentController {

    private final UserRepository userRepository;

    @Value("${paymee.api-token}")
    private String apiToken;

    @Value("${paymee.api-url:https://sandbox.paymee.tn/api/v2}")
    private String paymeeApiUrl;

    @Value("${paymee.ngrok-url:https://unobjectivized-nonnaval-adam.ngrok-free.dev}")
    private String ngrokUrl;

    @PostMapping("/init")
    public ResponseEntity<?> initPayment(@RequestBody Map<String, Object> body) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return ResponseEntity.status(401).body(Map.of("message", "Authentication required"));
            }

            double amount = Double.parseDouble(body.get("amount").toString());
            if (amount <= 0) {
                return ResponseEntity.badRequest().body(Map.of("message", "Amount must be greater than 0"));
            }

            String orderId = body.getOrDefault("orderId", "LOAN-" + System.currentTimeMillis()).toString();
            String note    = body.getOrDefault("description", "Remboursement prêt Mawalni").toString();

            // ✅ orderId dans le PATH → Paymee peut ajouter ?payment_token=...&transaction=... librement
            String returnUrl  = ngrokUrl + "/client/payment/callback/" + orderId;
            String cancelUrl  = ngrokUrl + "/client/payment/callback/" + orderId + "?status=fail";
            String webhookUrl = ngrokUrl + "/api/payment/paymee/webhook";

            // Phone
            String phone = (user.getNumTelephone() != null && !user.getNumTelephone().trim().isEmpty())
                    ? user.getNumTelephone().replaceAll("\\D", "")
                    : "90000000";
            if (phone.length() == 8) phone = "+216" + phone;

            Map<String, Object> payload = new HashMap<>();
            payload.put("amount",      amount);
            payload.put("note",        note);
            payload.put("first_name",  getFirstName(user.getName()));
            payload.put("last_name",   getLastName(user.getName()));
            payload.put("email",       user.getEmail());
            payload.put("phone",       phone);
            payload.put("return_url",  returnUrl);
            payload.put("cancel_url",  cancelUrl);
            payload.put("webhook_url", webhookUrl);
            payload.put("order_id",    orderId);

            log.info("=== PAYMEE REQUEST ===");
            log.info("Amount: {} | Order: {} | Return URL: {}", amount, orderId, returnUrl);
            log.info("Cancel URL : {}", cancelUrl);
            log.info("Webhook URL: {}", webhookUrl);

            RestTemplate rest = buildRestTemplate();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Token " + apiToken);

            ResponseEntity<Map> response = rest.postForEntity(
                    paymeeApiUrl + "/payments/create",
                    new HttpEntity<>(payload, headers),
                    Map.class);

            log.info("=== PAYMEE RESPONSE ===");
            log.info("HTTP Status: {}", response.getStatusCode());
            log.info("Full Body: {}", response.getBody());

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<?, ?> respBody = response.getBody();
                Boolean status = (Boolean) respBody.get("status");

                if (Boolean.TRUE.equals(status)) {
                    Map<?, ?> data = (Map<?, ?>) respBody.get("data");
                    if (data != null) {
                        String payUrl = (String) data.get("payment_url");
                        String token  = (String) data.get("token");

                        if (payUrl != null && !payUrl.trim().isEmpty()) {
                            log.info("✅ SUCCESS - Paymee Payment URL: {}", payUrl);
                            return ResponseEntity.ok(Map.of(
                                    "payUrl",      payUrl,
                                    "paymentRef",  token != null ? token : "",
                                    "orderId",     orderId
                            ));
                        }
                    }
                } else {
                    String msg = (String) respBody.get("message");
                    log.error("❌ PAYMEE REFUSED: {}", msg);
                    return ResponseEntity.status(502).body(Map.of(
                            "message",       "Paymee refused the request",
                            "paymeeMessage", msg != null ? msg : "Unknown error",
                            "details",       respBody
                    ));
                }
            }

            return ResponseEntity.status(502).body(Map.of("message", "Invalid response from Paymee"));

        } catch (Exception e) {
            log.error("Paymee init error", e);
            return ResponseEntity.status(500).body(Map.of("message", "Internal payment error: " + e.getMessage()));
        }
    }

    @PostMapping("/webhook")
    public ResponseEntity<?> webhook(@RequestBody Map<String, Object> body) {
        log.info("Paymee Webhook received: {}", body);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/verify/{token}")
    public ResponseEntity<?> verifyPayment(@PathVariable String token) {
        try {
            RestTemplate rest = buildRestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Token " + apiToken);

            ResponseEntity<Map> resp = rest.exchange(
                    paymeeApiUrl + "/payments/" + token + "/check",
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    Map.class);

            log.info("Verify response: {}", resp.getBody());
            return ResponseEntity.ok(resp.getBody());

        } catch (Exception e) {
            log.error("Verify error", e);
            return ResponseEntity.status(500).body(Map.of("message", "Verify error: " + e.getMessage()));
        }
    }

    // ── Utilitaires ────────────────────────────────────────────────────────
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return userRepository.findByEmail(auth.getName()).orElse(null);
    }

    private String getFirstName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "Client";
        return fullName.trim().split("\\s+")[0];
    }

    private String getLastName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "";
        String[] p = fullName.trim().split("\\s+");
        return p.length > 1 ? String.join(" ", java.util.Arrays.copyOfRange(p, 1, p.length)) : "";
    }

    private RestTemplate buildRestTemplate() throws Exception {
        SSLContext sslContext = org.apache.hc.core5.ssl.SSLContextBuilder.create()
                .loadTrustMaterial((chain, authType) -> true)
                .build();

        var socketFactory = org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder.create()
                .setSslContext(sslContext)
                .setHostnameVerifier((h, s) -> true)
                .build();

        var cm = org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder.create()
                .setSSLSocketFactory(socketFactory)
                .build();

        var httpClient = org.apache.hc.client5.http.impl.classic.HttpClients.custom()
                .setConnectionManager(cm)
                .build();

        return new RestTemplate(
                new org.springframework.http.client.HttpComponentsClientHttpRequestFactory(httpClient));
    }
}