package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.dto.AccountTransactionDTO;
import tn.esprit.backendmawalni.entities.enums.TransactionType;

import java.time.LocalDateTime;
import java.util.List;

public interface IAccountTransactionService {

    // Create
    AccountTransactionDTO createTransaction(AccountTransactionDTO transactionDTO);

    // Read
    AccountTransactionDTO getTransactionById(Long id);
    List<AccountTransactionDTO> getAllTransactions();
    List<AccountTransactionDTO> getTransactionsBySupplierCard(Long supplierCardId);
    List<AccountTransactionDTO> getTransactionsByType(TransactionType type);
    List<AccountTransactionDTO> getTransactionsByDateRange(LocalDateTime startDate, LocalDateTime endDate);

    // Update
    AccountTransactionDTO updateTransaction(Long id, AccountTransactionDTO transactionDTO);

    // Delete
    void deleteTransaction(Long id);
}