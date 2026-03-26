package tn.esprit.backendmawalni.controller;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Reçoit le redirect Paymee via ngrok (HTTPS)
 * et redirige vers le frontend Angular (HTTP localhost).
 *
 * Flux :
 *  Paymee → GET https://ngrok/client/payment/callback/LOAN-1-M2
 *                  ?payment_token=xxx&transaction=yyy
 *         → 302 → http://localhost:4200/client/payment/callback
 *                  ?order=LOAN-1-M2&payment_token=xxx&transaction=yyy
 *
 *  Annulation :
 *  Paymee → GET https://ngrok/client/payment/callback/LOAN-1-M2?status=fail
 *         → 302 → http://localhost:4200/client/payment/callback
 *                  ?order=LOAN-1-M2&status=fail
 */
@Slf4j
@RestController
public class PaymentRedirectController {

    private static final String FRONTEND_CALLBACK = "http://localhost:4200/client/payment/callback";

    /**
     * Route principale : orderId dans le path.
     * Paymee appelle cette URL et ajoute ?payment_token=...&transaction=...
     */
    @GetMapping("/client/payment/callback/{orderId}")
    public void redirectWithOrderId(
            HttpServletResponse response,
            @PathVariable String orderId,
            @RequestParam Map<String, String> params) throws IOException {

        // On injecte orderId comme param pour qu'Angular le lise via queryParamMap
        Map<String, String> allParams = new LinkedHashMap<>();
        allParams.put("order", orderId);
        allParams.putAll(params);   // payment_token, transaction, status éventuels

        String target = buildRedirectUrl(allParams);
        log.info("Redirect (with orderId) → {}", target);
        response.sendRedirect(target);
    }

    /**
     * Route fallback : sans orderId dans le path (cas imprévus).
     */
    @GetMapping("/client/payment/callback")
    public void redirectFallback(
            HttpServletResponse response,
            @RequestParam Map<String, String> params) throws IOException {

        String target = buildRedirectUrl(params);
        log.info("Redirect (fallback) → {}", target);
        response.sendRedirect(target);
    }

    // ── Utilitaires ────────────────────────────────────────────────────────
    private String buildRedirectUrl(Map<String, String> params) {
        if (params.isEmpty()) return FRONTEND_CALLBACK;

        String query = params.entrySet().stream()
                .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
                .collect(Collectors.joining("&"));

        return FRONTEND_CALLBACK + "?" + query;
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}