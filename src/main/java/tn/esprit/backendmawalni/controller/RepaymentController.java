package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import tn.esprit.backendmawalni.dto.RepaymentRequestDTO;
import tn.esprit.backendmawalni.dto.RepaymentResponseDTO;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.RepaymentService;

import javax.net.ssl.SSLContext;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/repayments")
@RequiredArgsConstructor
public class RepaymentController {

    private final RepaymentService repaymentService;
    private final UserRepository   userRepository;

    @Value("${paymee.api-token}")
    private String paymeeApiToken;

    @Value("${paymee.api-url:https://sandbox.paymee.tn/api/v2}")
    private String paymeeApiUrl;

    // ── GET ALL ───────────────────────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<List<RepaymentResponseDTO>> getAllRepayments() {
        return ResponseEntity.ok(repaymentService.getAll());
    }

    // ── GET ONE ───────────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<RepaymentResponseDTO> getRepayment(@PathVariable Long id) {
        return ResponseEntity.ok(repaymentService.getById(id));
    }

    // ── CREATE ────────────────────────────────────────────────────────────────
    @PostMapping
    public ResponseEntity<RepaymentResponseDTO> addRepayment(@RequestBody RepaymentRequestDTO dto) {
        return new ResponseEntity<>(repaymentService.create(dto), HttpStatus.CREATED);
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────
    @PutMapping("/{id}")
    public ResponseEntity<RepaymentResponseDTO> updateRepayment(
            @PathVariable Long id, @RequestBody RepaymentRequestDTO dto) {
        return ResponseEntity.ok(repaymentService.update(id, dto));
    }

    // ── DELETE ────────────────────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRepayment(@PathVariable Long id) {
        repaymentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── GET BY LOAN ───────────────────────────────────────────────────────────
    @GetMapping("/loan/{loanId}")
    public ResponseEntity<List<RepaymentResponseDTO>> getByLoan(@PathVariable Long loanId) {
        return ResponseEntity.ok(repaymentService.getByLoanId(loanId));
    }

    // ── PATCH STATUS (admin confirm/reject) ───────────────────────────────────
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        try {
            String newStatus = body.get("status");
            if (newStatus == null || newStatus.isBlank())
                return ResponseEntity.badRequest().body(Map.of("message", "status is required"));

            List<String> allowed = List.of("PAID", "FAILED", "PENDING_VERIFICATION", "COMPLETED");
            if (!allowed.contains(newStatus))
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Invalid status. Allowed: " + allowed));

            RepaymentRequestDTO dto = new RepaymentRequestDTO();
            dto.setStatus(newStatus);
            RepaymentResponseDTO updated = repaymentService.update(id, dto);

            log.info("✅ Repayment #{} status updated to {}", id, newStatus);
            return ResponseEntity.ok(updated);

        } catch (Exception e) {
            log.error("updateStatus error", e);
            return ResponseEntity.status(500).body(Map.of("message", e.getMessage()));
        }
    }

    // ── CONFIRM CARD PAYMENT (Paymee callback) ────────────────────────────────
    @PostMapping("/confirm-card")
    public ResponseEntity<?> confirmCardPayment(@RequestBody Map<String, String> body) {
        try {
            String paymentToken  = body.get("paymentToken");
            String transactionId = body.getOrDefault("transactionId", "");
            String orderId       = body.getOrDefault("orderId", "");

            if (paymentToken == null || paymentToken.isBlank())
                return ResponseEntity.badRequest().body(Map.of("message", "paymentToken is required"));

            // 1. Re-verify with Paymee
            RestTemplate rest = buildRestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Token " + paymeeApiToken);

            ResponseEntity<Map> verifyResp = rest.exchange(
                    paymeeApiUrl + "/payments/" + paymentToken + "/check",
                    HttpMethod.GET, new HttpEntity<>(headers), Map.class);

            if (!verifyResp.getStatusCode().is2xxSuccessful() || verifyResp.getBody() == null)
                return ResponseEntity.status(502).body(Map.of("message", "Paymee verification failed"));

            Map<?, ?> data = (Map<?, ?>) verifyResp.getBody().get("data");
            if (data == null)
                return ResponseEntity.status(502).body(Map.of("message", "Invalid Paymee response"));

            Boolean paid = (Boolean) data.get("payment_status");
            if (!Boolean.TRUE.equals(paid))
                return ResponseEntity.status(400).body(Map.of("message", "Payment not confirmed by Paymee"));

            double amount = Double.parseDouble(data.get("amount").toString());

            // 2. Parse orderId: LOAN-{loanId}-M{month}
            java.util.regex.Matcher m =
                    java.util.regex.Pattern.compile("^LOAN-(\\d+)-M(\\d+)$").matcher(orderId);
            if (!m.matches())
                return ResponseEntity.badRequest().body(Map.of("message", "Invalid orderId: " + orderId));

            long loanId = Long.parseLong(m.group(1));
            int  month  = Integer.parseInt(m.group(2));

            // 3. Idempotence check
            boolean alreadySaved = repaymentService.getByLoanId(loanId).stream()
                    .anyMatch(r -> month == r.getInstalmentMonth() && "PAID".equals(r.getStatus()));
            if (alreadySaved) {
                log.info("Duplicate payment ignored — LOAN-{} M{}", loanId, month);
                return ResponseEntity.ok(Map.of("message", "Already recorded", "duplicate", true));
            }

            // 4. Save repayment
            User user = getCurrentUser();
            RepaymentRequestDTO dto = new RepaymentRequestDTO();
            dto.setLoanId(loanId);
            dto.setAmount((float) amount);
            dto.setRepaymentDate(LocalDate.now());
            dto.setStatus("PAID");
            dto.setPaymentMethod("CARD");
            dto.setTransferReference(transactionId);
            dto.setBankName("Paymee");
            dto.setInstalmentMonth(month);
            if (user != null) dto.setUserId(user.getUserId());

            RepaymentResponseDTO saved = repaymentService.create(dto);
            log.info("✅ Card payment saved — LOAN-{} M{} — {} TND — id={}", loanId, month, amount, saved.getRepaymentId());
            return ResponseEntity.ok(saved);

        } catch (Exception e) {
            log.error("confirm-card error", e);
            return ResponseEntity.status(500).body(Map.of("message", "Error: " + e.getMessage()));
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal()))
            return null;
        return userRepository.findByEmail(auth.getName()).orElse(null);
    }

    private RestTemplate buildRestTemplate() throws Exception {
        SSLContext sslContext = org.apache.hc.core5.ssl.SSLContextBuilder.create()
                .loadTrustMaterial((chain, authType) -> true).build();
        var sf = org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder.create()
                .setSslContext(sslContext).setHostnameVerifier((h, s) -> true).build();
        var cm = org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder.create()
                .setSSLSocketFactory(sf).build();
        var client = org.apache.hc.client5.http.impl.classic.HttpClients.custom()
                .setConnectionManager(cm).build();
        return new RestTemplate(new org.springframework.http.client.HttpComponentsClientHttpRequestFactory(client));
    }
}