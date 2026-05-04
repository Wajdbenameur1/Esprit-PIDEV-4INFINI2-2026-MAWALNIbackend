package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.ApiResponse;
import tn.esprit.backendmawalni.dto.CardAccountDTO;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;
import tn.esprit.backendmawalni.exceptions.AccountAlreadyExistsException;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ICardAccountService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/card-accounts")
public class CardAccountController {

    private static final Logger log = LoggerFactory.getLogger(CardAccountController.class);
    private final ICardAccountService accountService;
    private final UserRepository userRepository;

    @Autowired
    public CardAccountController(ICardAccountService accountService, UserRepository userRepository) {
        this.accountService = accountService;
        this.userRepository = userRepository;
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<ApiResponse<CardAccountDTO>> createAccount(
            @Valid @RequestBody CardAccountDTO accountDTO) {
        log.info("REST request to create virtual card account");
        try {
            CardAccountDTO created = accountService.createAccount(accountDTO);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success(created, "Virtual card account created successfully"));
        } catch (AccountAlreadyExistsException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CardAccountDTO>>> getAllAccounts() {
        log.info("REST request to get all accounts");
        List<CardAccountDTO> accounts = accountService.getAllAccounts();
        return ResponseEntity.ok(
                ApiResponse.success(accounts, accounts.size() + " compte(s) trouvé(s)"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CardAccountDTO>> getAccountById(@PathVariable Long id) {
        log.info("REST request to get account ID: {}", id);
        return ResponseEntity.ok(ApiResponse.success(accountService.getAccountById(id)));
    }

    @GetMapping("/number/{accountNumber}")
    public ResponseEntity<ApiResponse<CardAccountDTO>> getAccountByNumber(
            @PathVariable String accountNumber) {
        log.info("REST request to get account number: {}", accountNumber);
        return ResponseEntity.ok(ApiResponse.success(accountService.getAccountByNumber(accountNumber)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CardAccountDTO>> updateAccount(
            @PathVariable Long id,
            @Valid @RequestBody CardAccountDTO accountDTO) {
        log.info("REST request to update account ID: {}", id);
        return ResponseEntity.ok(
                ApiResponse.success(accountService.updateAccount(id, accountDTO),
                        "Compte mis à jour avec succès"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(@PathVariable Long id) {
        log.info("REST request to delete account ID: {}", id);
        accountService.deleteAccount(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Compte supprimé avec succès"));
    }

    // ── Photo de référence (face ID) ──────────────────────────────────────────

    /**
     * Upload ou mise à jour de la photo de référence.
     * Body : { "photo": "data:image/jpeg;base64,/9j/4AAQ..." }
     */
    @PostMapping("/{id}/photo")
    public ResponseEntity<ApiResponse<Void>> uploadPhoto(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        log.info("REST request to upload reference photo for account ID: {}", id);
        String base64Photo = body.get("photo");
        if (base64Photo == null || base64Photo.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Le champ 'photo' est requis"));
        }
        accountService.uploadPhoto(id, base64Photo);
        return ResponseEntity.ok(ApiResponse.success(null, "Photo de référence enregistrée ✅"));
    }

    /**
     * Retourne la photo de référence en bytes (image/jpeg).
     * Utilisé directement par face-api.js via faceapi.fetchImage().
     * Endpoint PUBLIC — déclaré dans SecurityConfig.
     * Pas de header CORS manuel ici — géré par corsConfigurationSource().
     */
    @GetMapping("/{id}/photo")
    public ResponseEntity<byte[]> getPhoto(@PathVariable Long id) {
        log.info("REST request to get reference photo for account ID: {}", id);
        byte[] photo = accountService.getPhoto(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_JPEG);
        return ResponseEntity.ok().headers(headers).body(photo);
    }

    // ── Requêtes métier ───────────────────────────────────────────────────────

    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<List<CardAccountDTO>>> getAccountsByStatus(
            @PathVariable AccountStatus status) {
        List<CardAccountDTO> accounts = accountService.getAccountsByStatus(status);
        return ResponseEntity.ok(ApiResponse.success(accounts));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<CardAccountDTO>>> getAccountsByUser(
            @PathVariable Long userId) {
        List<CardAccountDTO> accounts = accountService.getAccountsByUser(userId);
        return ResponseEntity.ok(
                ApiResponse.success(accounts, accounts.size() + " compte(s) pour cet utilisateur"));
    }

    @GetMapping("/user/{userId}/count")
    public ResponseEntity<ApiResponse<Long>> countAccountsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.success(accountService.countAccountsByUser(userId)));
    }

    @GetMapping("/user/{userId}/total-balance")
    public ResponseEntity<ApiResponse<BigDecimal>> getTotalBalanceByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(
                ApiResponse.success(accountService.getTotalBalanceByUser(userId),
                        "Solde total de l'utilisateur"));
    }

    @GetMapping("/balance-greater-than")
    public ResponseEntity<ApiResponse<List<CardAccountDTO>>> getAccountsWithBalanceGreaterThan(
            @RequestParam BigDecimal amount) {
        List<CardAccountDTO> accounts = accountService.getAccountsWithBalanceGreaterThan(amount);
        return ResponseEntity.ok(ApiResponse.success(accounts));
    }

    @PatchMapping("/{id}/recharge")
    public ResponseEntity<ApiResponse<CardAccountDTO>> rechargeAccount(
            @PathVariable Long id,
            @RequestParam BigDecimal amount) {
        log.info("REST request to recharge account ID: {} with amount: {}", id, amount);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Amount must be positive"));
        }
        CardAccountDTO result = accountService.creditFromTransaction(id, amount);
        return ResponseEntity.ok(ApiResponse.success(result,
                "Account recharged by " + amount + " TND successfully"));
    }

    // ── Check existing account/card for authenticated user ────────────────────

    @GetMapping("/check-existing")
    public ResponseEntity<?> checkExisting() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "UNAUTHORIZED", "message", "Authentication required"));
        }
        String email = auth.getName();
        var userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "USER_NOT_FOUND", "message", "User not found"));
        }
        Long userId = userOpt.get().getUserId();
        java.util.Map<String, Object> result = accountService.checkExistingForUser(userId);
        return ResponseEntity.ok(result);
    }
}