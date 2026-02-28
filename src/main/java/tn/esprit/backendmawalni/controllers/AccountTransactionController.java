package tn.esprit.backendmawalni.controllers;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.AccountTransactionDTO;
import tn.esprit.backendmawalni.entities.enums.TransactionType;
import tn.esprit.backendmawalni.services.IAccountTransactionService;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
@CrossOrigin(origins = "*")
public class AccountTransactionController {

    private static final Logger log = LoggerFactory.getLogger(AccountTransactionController.class);

    private final IAccountTransactionService transactionService;

    @Autowired
    public AccountTransactionController(IAccountTransactionService transactionService) {
        this.transactionService = transactionService;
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
    public ResponseEntity<AccountTransactionDTO> createTransaction(
            @Valid @RequestBody AccountTransactionDTO transactionDTO) {
        log.info("REST request to create transaction");
        AccountTransactionDTO createdTransaction = transactionService.createTransaction(transactionDTO);
        return new ResponseEntity<>(createdTransaction, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<AccountTransactionDTO>> getAllTransactions() {
        log.info("REST request to get all transactions");
        List<AccountTransactionDTO> transactions = transactionService.getAllTransactions();
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountTransactionDTO> getTransactionById(@PathVariable Long id) {
        log.info("REST request to get transaction with ID: {}", id);
        AccountTransactionDTO transaction = transactionService.getTransactionById(id);
        return ResponseEntity.ok(transaction);
    }

    @GetMapping("/supplier-card/{supplierCardId}")
    public ResponseEntity<List<AccountTransactionDTO>> getTransactionsBySupplierCard(
            @PathVariable Long supplierCardId) {
        log.info("REST request to get transactions for supplier card ID: {}", supplierCardId);
        List<AccountTransactionDTO> transactions = transactionService.getTransactionsBySupplierCard(supplierCardId);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/by-card/{supplierCardId}")   // ← alias pour le frontend Angular
    public ResponseEntity<List<AccountTransactionDTO>> getTransactionsByCardAlias(
            @PathVariable Long supplierCardId) {
        log.info("REST request to get transactions for supplier card ID (alias): {}", supplierCardId);
        List<AccountTransactionDTO> transactions = transactionService.getTransactionsBySupplierCard(supplierCardId);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/type/{type}")
    public ResponseEntity<List<AccountTransactionDTO>> getTransactionsByType(
            @PathVariable TransactionType type) {
        log.info("REST request to get transactions by type: {}", type);
        List<AccountTransactionDTO> transactions = transactionService.getTransactionsByType(type);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/date-range")
    public ResponseEntity<List<AccountTransactionDTO>> getTransactionsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        log.info("REST request to get transactions between {} and {}", startDate, endDate);
        List<AccountTransactionDTO> transactions = transactionService.getTransactionsByDateRange(startDate, endDate);
        return ResponseEntity.ok(transactions);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AccountTransactionDTO> updateTransaction(
            @PathVariable Long id,
            @Valid @RequestBody AccountTransactionDTO transactionDTO) {
        log.info("REST request to update transaction with ID: {}", id);
        AccountTransactionDTO updatedTransaction = transactionService.updateTransaction(id, transactionDTO);
        return ResponseEntity.ok(updatedTransaction);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteTransaction(@PathVariable Long id) {
        log.info("REST request to delete transaction with ID: {}", id);
        transactionService.deleteTransaction(id);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Transaction supprimée avec succès");
        response.put("transactionId", id.toString());
        return ResponseEntity.ok(response);
    }
}