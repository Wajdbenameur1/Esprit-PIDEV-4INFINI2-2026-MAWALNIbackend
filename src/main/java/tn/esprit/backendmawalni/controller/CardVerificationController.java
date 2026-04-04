package tn.esprit.backendmawalni.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.CardAccount;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repository.CardAccountRepository;
import tn.esprit.backendmawalni.service.impl.OtpServiceImpl;

import java.util.Map;

@RestController
@RequestMapping("/api/card-verification")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class CardVerificationController {

    private final OtpServiceImpl otpService;
    private final CardAccountRepository accountRepo;

    @PostMapping("/request-otp")
    public ResponseEntity<?> requestOtp(@RequestBody Map<String, String> body) {
        String accountNumber = body.get("accountNumber");
        String phoneInput    = body.get("phoneNumber");

        CardAccount account = accountRepo.findByAccountNumber(accountNumber)
                .orElseThrow(() ->
                        new ResourceNotFoundException("CardAccount", "accountNumber", accountNumber));

        // numTelephone est le champ dans User.java (pas phoneNumber)
        String phoneInDb = account.getUser().getNumTelephone();

        String normalizedInput = normalizePhone(phoneInput);
        String normalizedDb    = normalizePhone(phoneInDb);

        if (!normalizedInput.equals(normalizedDb)) {
            try { Thread.sleep(600); } catch (InterruptedException ignored) {}
            return ResponseEntity.status(403)
                    .body(Map.of("error",
                            "Le numéro de téléphone ne correspond pas à ce compte"));
        }

        String otp = otpService.generateOtp(accountNumber);
        System.out.println("[DEV] OTP pour " + accountNumber + " : " + otp);
        // En prod : smsService.send(phoneInDb, "Mawalni: votre code est " + otp);

        String masked = "+216 •• ••• " +
                normalizedDb.substring(normalizedDb.length() - 3);

        return ResponseEntity.ok(Map.of(
                "maskedPhone", masked,
                "message", "Code envoyé"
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

    // Normalise → 8 chiffres locaux tunisiens
    private String normalizePhone(String phone) {
        if (phone == null) return "";
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.startsWith("00216")) digits = digits.substring(5);
        else if (digits.startsWith("216")) digits = digits.substring(3);
        return digits;
    }
}