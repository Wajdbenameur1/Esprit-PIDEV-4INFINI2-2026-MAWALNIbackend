package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.AccountTransactionDTO;
import tn.esprit.backendmawalni.dto.ApiResponse;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.entities.enums.TransactionType;
import tn.esprit.backendmawalni.service.IAccountTransactionService;
import tn.esprit.backendmawalni.service.ICommandService;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping({"/api/transactions", "/api/account-transactions"})
@CrossOrigin(origins = "*")
public class AccountTransactionController {

    private static final Logger log = LoggerFactory.getLogger(AccountTransactionController.class);
    private final IAccountTransactionService transactionService;

    @Autowired
    public AccountTransactionController(IAccountTransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AccountTransactionDTO>> createTransaction(
            @Valid @RequestBody AccountTransactionDTO transactionDTO) {
        log.info("REST request to create transaction");
        AccountTransactionDTO created = transactionService.createTransaction(transactionDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Transaction créée avec succès"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AccountTransactionDTO>>> getAllTransactions() {
        log.info("REST request to get all transactions");
        List<AccountTransactionDTO> transactions = transactionService.getAllTransactions();
        return ResponseEntity.ok(ApiResponse.success(transactions, transactions.size() + " transaction(s) trouvée(s)"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AccountTransactionDTO>> getTransactionById(@PathVariable Long id) {
        log.info("REST request to get transaction with ID: {}", id);
        return ResponseEntity.ok(ApiResponse.success(transactionService.getTransactionById(id)));
    }

    @GetMapping("/supplier-card/{supplierCardId}")
    public ResponseEntity<ApiResponse<List<AccountTransactionDTO>>> getTransactionsBySupplierCard(
            @PathVariable Long supplierCardId) {
        log.info("REST request to get transactions for supplier card ID: {}", supplierCardId);
        return ResponseEntity.ok(ApiResponse.success(transactionService.getTransactionsBySupplierCard(supplierCardId)));
    }

    @GetMapping("/by-card/{supplierCardId}")
    public ResponseEntity<ApiResponse<List<AccountTransactionDTO>>> getTransactionsByCardAlias(
            @PathVariable Long supplierCardId) {
        log.info("REST request to get transactions for supplier card ID (alias): {}", supplierCardId);
        return ResponseEntity.ok(ApiResponse.success(transactionService.getTransactionsBySupplierCard(supplierCardId)));
    }

    @GetMapping("/type/{type}")
    public ResponseEntity<ApiResponse<List<AccountTransactionDTO>>> getTransactionsByType(
            @PathVariable TransactionType type) {
        log.info("REST request to get transactions by type: {}", type);
        return ResponseEntity.ok(ApiResponse.success(transactionService.getTransactionsByType(type)));
    }

    @GetMapping("/date-range")
    public ResponseEntity<ApiResponse<List<AccountTransactionDTO>>> getTransactionsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        log.info("REST request to get transactions between {} and {}", startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success(transactionService.getTransactionsByDateRange(startDate, endDate)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AccountTransactionDTO>> updateTransaction(
            @PathVariable Long id,
            @Valid @RequestBody AccountTransactionDTO transactionDTO) {
        log.info("REST request to update transaction with ID: {}", id);
        return ResponseEntity.ok(ApiResponse.success(transactionService.updateTransaction(id, transactionDTO), "Transaction mise à jour avec succès"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTransaction(@PathVariable Long id) {
        log.info("REST request to delete transaction with ID: {}", id);
        transactionService.deleteTransaction(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Transaction supprimée avec succès"));
    }


}