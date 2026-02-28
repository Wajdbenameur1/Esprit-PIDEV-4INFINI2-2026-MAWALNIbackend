package tn.esprit.backendmawalni.controllers;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CardAccountDTO;
import tn.esprit.backendmawalni.dto.CardAccountDTO.CreateValidation;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;
import tn.esprit.backendmawalni.services.ICardAccountService;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    // ── Gestion des erreurs de validation ─────────────────────────────────────
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            errors.put(field, message);
        });
        return errors;
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<CardAccountDTO> createAccount(
            @Valid @RequestBody CardAccountDTO accountDTO) {
        log.info("REST request to create card account");
        CardAccountDTO createdAccount = accountService.createAccount(accountDTO);
        return new ResponseEntity<>(createdAccount, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<CardAccountDTO>> getAllAccounts() {
        log.info("REST request to get all accounts");
        List<CardAccountDTO> accounts = accountService.getAllAccounts();
        return ResponseEntity.ok(accounts);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CardAccountDTO> getAccountById(@PathVariable Long id) {
        log.info("REST request to get account with ID: {}", id);
        CardAccountDTO account = accountService.getAccountById(id);
        return ResponseEntity.ok(account);
    }

    @GetMapping("/number/{accountNumber}")
    public ResponseEntity<CardAccountDTO> getAccountByNumber(@PathVariable String accountNumber) {
        log.info("REST request to get account with number: {}", accountNumber);
        CardAccountDTO account = accountService.getAccountByNumber(accountNumber);
        return ResponseEntity.ok(account);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CardAccountDTO> updateAccount(
            @PathVariable Long id,
            @Valid @RequestBody CardAccountDTO accountDTO) {
        log.info("REST request to update account with ID: {}", id);
        CardAccountDTO updatedAccount = accountService.updateAccount(id, accountDTO);
        return ResponseEntity.ok(updatedAccount);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAccount(@PathVariable Long id) {
        log.info("REST request to delete account with ID: {}", id);
        accountService.deleteAccount(id);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Compte supprimé avec succès");
        response.put("accountId", id.toString());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<CardAccountDTO>> getAccountsByStatus(@PathVariable AccountStatus status) {
        log.info("REST request to get accounts with status: {}", status);
        List<CardAccountDTO> accounts = accountService.getAccountsByStatus(status);
        return ResponseEntity.ok(accounts);
    }

    @PostMapping("/{accountId}/deposit")
    public ResponseEntity<CardAccountDTO> deposit(
            @PathVariable Long accountId,
            @RequestParam BigDecimal amount) {
        log.info("REST request to deposit {} to account ID: {}", amount, accountId);
        CardAccountDTO account = accountService.deposit(accountId, amount);
        return ResponseEntity.ok(account);
    }

    @PostMapping("/{accountId}/withdraw")
    public ResponseEntity<CardAccountDTO> withdraw(
            @PathVariable Long accountId,
            @RequestParam BigDecimal amount) {
        log.info("REST request to withdraw {} from account ID: {}", amount, accountId);
        CardAccountDTO account = accountService.withdraw(accountId, amount);
        return ResponseEntity.ok(account);
    }

    @PostMapping("/transfer")
    public ResponseEntity<Map<String, String>> transfer(
            @RequestParam Long fromAccountId,
            @RequestParam Long toAccountId,
            @RequestParam BigDecimal amount) {
        log.info("REST request to transfer {} from account {} to account {}",
                amount, fromAccountId, toAccountId);
        accountService.transfer(fromAccountId, toAccountId, amount);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Transfert effectué avec succès");
        response.put("amount", amount.toString());
        return ResponseEntity.ok(response);
    }
}