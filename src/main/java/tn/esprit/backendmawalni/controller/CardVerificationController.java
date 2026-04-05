package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.CardAccount;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repository.CardAccountRepository;
import tn.esprit.backendmawalni.service.IOtpService;

import java.util.Map;

@RestController
@RequestMapping("/api/card-verification")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class CardVerificationController {

    private final IOtpService otpService;
    private final CardAccountRepository accountRepo;

    @PostMapping("/request-otp")
    public ResponseEntity<?> requestOtp(@RequestBody Map<String, String> body) {
        String accountNumber = body.get("accountNumber");
        String phoneInput    = body.get("phoneNumber");

        CardAccount account = accountRepo.findByAccountNumber(accountNumber)
                .orElseThrow(() ->
                        new ResourceNotFoundException("CardAccount", "accountNumber", accountNumber));

        String phoneInDb = account.getUser().getNumTelephone();

        String normalizedInput = normalizePhone(phoneInput);
        String normalizedDb    = normalizePhone(phoneInDb);

        if (!normalizedInput.equals(normalizedDb)) {
            try { Thread.sleep(600); } catch (InterruptedException ignored) {}
            return ResponseEntity.status(403)
                    .body(Map.of("error",
                            "Le numéro de téléphone ne correspond pas à ce compte"));
        }

        // ← REMPLACE generateOtp + System.out par generateAndSend
        otpService.generateAndSend(accountNumber, normalizedDb);

        String masked = "+216 •• ••• " +
                normalizedDb.substring(normalizedDb.length() - 3);

        return ResponseEntity.ok(Map.of(
                "maskedPhone", masked,
                "message", "Code envoyé sur WhatsApp ✅"
        ));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestBody Map<String, String> body) {
        String accountNumber = body.get("accountNumber");
        String code          = body.get("code");

        boolean valid = otpService.verifyOtp(accountNumber, code);
        if (!valid) {
            return ResponseEntity.status(401)
                    .body(Map.of("error", "Code incorrect ou expiré"));
        }

        return ResponseEntity.ok(Map.of(
                "verified", true,
                "message", "Identité confirmée"
        ));
    }

    private String normalizePhone(String phone) {
        if (phone == null) return "";
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.startsWith("00216")) digits = digits.substring(5);
        else if (digits.startsWith("216")) digits = digits.substring(3);
        return digits;
    }
}