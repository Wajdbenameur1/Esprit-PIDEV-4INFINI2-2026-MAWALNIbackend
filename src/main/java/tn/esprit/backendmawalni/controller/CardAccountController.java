package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.ApiResponse;
import tn.esprit.backendmawalni.dto.CardAccountDTO;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;
import tn.esprit.backendmawalni.service.ICardAccountService;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/card-accounts")
@CrossOrigin(origins = "*")
public class CardAccountController {

    private static final Logger log = LoggerFactory.getLogger(CardAccountController.class);
    private final ICardAccountService accountService;

    @Autowired
    public CardAccountController(ICardAccountService accountService) {
        this.accountService = accountService;
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<ApiResponse<CardAccountDTO>> createAccount(
            @Valid @RequestBody CardAccountDTO accountDTO) {
        log.info("REST request to create virtual card account");
        CardAccountDTO created = accountService.createAccount(accountDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Compte virtuel créé avec succès"));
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

    // ── Requêtes métier ───────────────────────────────────────────────────────

    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<List<CardAccountDTO>>> getAccountsByStatus(
            @PathVariable AccountStatus status) {
        log.info("REST request to get accounts with status: {}", status);
        List<CardAccountDTO> accounts = accountService.getAccountsByStatus(status);
        return ResponseEntity.ok(ApiResponse.success(accounts));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<CardAccountDTO>>> getAccountsByUser(
            @PathVariable Long userId) {
        log.info("REST request to get accounts for user ID: {}", userId);
        List<CardAccountDTO> accounts = accountService.getAccountsByUser(userId);
        return ResponseEntity.ok(
                ApiResponse.success(accounts, accounts.size() + " compte(s) pour cet utilisateur"));
    }

    @GetMapping("/user/{userId}/count")
    public ResponseEntity<ApiResponse<Long>> countAccountsByUser(@PathVariable Long userId) {
        log.info("REST request to count accounts for user ID: {}", userId);
        return ResponseEntity.ok(ApiResponse.success(accountService.countAccountsByUser(userId)));
    }

    @GetMapping("/user/{userId}/total-balance")
    public ResponseEntity<ApiResponse<BigDecimal>> getTotalBalanceByUser(@PathVariable Long userId) {
        log.info("REST request to get total balance for user ID: {}", userId);
        return ResponseEntity.ok(
                ApiResponse.success(accountService.getTotalBalanceByUser(userId),
                        "Solde total de l'utilisateur"));
    }

    @GetMapping("/balance-greater-than")
    public ResponseEntity<ApiResponse<List<CardAccountDTO>>> getAccountsWithBalanceGreaterThan(
            @RequestParam BigDecimal amount) {
        log.info("REST request to get accounts with balance > {}", amount);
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
                    .body(ApiResponse.error("Le montant doit être positif"));
        }
        CardAccountDTO result = accountService.creditFromTransaction(id, amount);
        return ResponseEntity.ok(ApiResponse.success(result,
                "Compte rechargé de " + amount + " DT avec succès"));
    }

}