package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.dto.CardAccountDTO;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;

import java.math.BigDecimal;
import java.util.List;

public interface ICardAccountService {

    // ── CRUD de base ──────────────────────────────────────────────────────────
    CardAccountDTO createAccount(CardAccountDTO accountDTO);
    CardAccountDTO getAccountById(Long id);
    CardAccountDTO getAccountByNumber(String accountNumber);
    List<CardAccountDTO> getAllAccounts();
    CardAccountDTO updateAccount(Long id, CardAccountDTO accountDTO);
    void deleteAccount(Long id);

    // ── Requêtes métier ───────────────────────────────────────────────────────
    List<CardAccountDTO> getAccountsByUser(Long userId);
    List<CardAccountDTO> getAccountsByStatus(AccountStatus status);
    List<CardAccountDTO> getAccountsWithBalanceGreaterThan(BigDecimal minBalance);
    Long countAccountsByUser(Long userId);
    BigDecimal getTotalBalanceByUser(Long userId);

    // ── Opérations virtuelles (débitées via transactions) ─────────────────────
    // Le solde est mis à jour automatiquement lors d'une AccountTransaction
    // Pas de dépôt/retrait espèces — carte virtuelle uniquement
    CardAccountDTO creditFromTransaction(Long accountId, BigDecimal amount);
    CardAccountDTO debitFromTransaction(Long accountId, BigDecimal amount);
}