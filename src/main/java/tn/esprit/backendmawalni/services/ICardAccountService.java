package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.dto.CardAccountDTO;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;

import java.math.BigDecimal;
import java.util.List;

public interface ICardAccountService {

    // CRUD
    CardAccountDTO createAccount(CardAccountDTO accountDTO);
    CardAccountDTO getAccountById(Long id);
    CardAccountDTO getAccountByNumber(String accountNumber);
    List<CardAccountDTO> getAllAccounts();
    CardAccountDTO updateAccount(Long id, CardAccountDTO accountDTO);
    void deleteAccount(Long id);

    // Requêtes métier
    List<CardAccountDTO> getAccountsByUser(Long userId);
    List<CardAccountDTO> getAccountsByStatus(AccountStatus status);
    List<CardAccountDTO> getAccountsWithBalanceGreaterThan(BigDecimal balance);
    Long countAccountsByUser(Long userId);
    BigDecimal getTotalBalanceByUser(Long userId);

    // Opérations sur le solde
    CardAccountDTO deposit(Long accountId, BigDecimal amount);
    CardAccountDTO withdraw(Long accountId, BigDecimal amount);
    CardAccountDTO transfer(Long fromAccountId, Long toAccountId, BigDecimal amount);
}