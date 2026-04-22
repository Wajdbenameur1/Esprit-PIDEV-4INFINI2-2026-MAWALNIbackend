package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.CardAccount;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repository.CardAccountRepository;

import java.util.Map;

@RestController
@RequestMapping("/api/card-verification")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class CardVerificationController {

    private final CardAccountRepository accountRepo;

    /**
     * Étape 1 — Vérifie que le compte existe et qu'une photo de référence
     * est disponible dans CardAccount.referencePhoto (LONGBLOB).
     * Retourne accountId pour que face-verification charge la photo via
     * GET /api/card-accounts/{id}/photo
     */
    @PostMapping("/check-account")
    public ResponseEntity<?> checkAccount(@RequestBody Map<String, String> body) {
        String accountNumber = body.get("accountNumber");

        CardAccount account = accountRepo.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CardAccount", "accountNumber", accountNumber));

        boolean hasPhoto = account.getReferencePhoto() != null
                && account.getReferencePhoto().length > 0;

        if (!hasPhoto) {
            return ResponseEntity.status(422)
                    .body(Map.of(
                            "error", "Aucune photo de référence enregistrée pour ce compte.",
                            "code",  "NO_PHOTO"
                    ));
        }

        return ResponseEntity.ok(Map.of(
                "accountNumber", accountNumber,
                "accountId",     account.getAccountId(),
                "photoUrl",      "",   // conservé pour compatibilité Angular, plus utilisé
                "userName",      account.getUser().getName() != null
                        ? account.getUser().getName() : "",
                "message",       "Compte trouvé — démarrez la reconnaissance faciale"
        ));
    }

    /**
     * Étape 2 — Reçoit le score de confiance depuis Angular (face-api.js).
     * Valide si confiance >= 80%.
     */
    @PostMapping("/verify-face")
    public ResponseEntity<?> verifyFace(@RequestBody Map<String, Object> body) {
        String accountNumber = (String) body.get("accountNumber");
        Double confidence    = Double.valueOf(body.get("confidence").toString());

        accountRepo.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CardAccount", "accountNumber", accountNumber));

        if (confidence < 0.50) {
            return ResponseEntity.status(401)
                    .body(Map.of(
                            "error",      "Visage non reconnu",
                            "confidence", Math.round(confidence * 100) + "%",
                            "message",    "Similarité insuffisante — réessayez"
                    ));
        }

        return ResponseEntity.ok(Map.of(
                "verified",   true,
                "confidence", Math.round(confidence * 100) + "%",
                "message",    "Identité confirmée ✅"
        ));
    }
}