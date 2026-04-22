package tn.esprit.backendmawalni.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.AccountTransactionDTO;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.SupplierCard;
import tn.esprit.backendmawalni.entities.enums.TransactionType;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repository.AccountTransactionRepository;
import tn.esprit.backendmawalni.repository.SupplierCardRepository;
import tn.esprit.backendmawalni.service.IAccountTransactionService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class AccountTransactionServiceImpl implements IAccountTransactionService {

    private static final Logger log = LoggerFactory.getLogger(AccountTransactionServiceImpl.class);

    private final AccountTransactionRepository transactionRepository;
    private final SupplierCardRepository supplierCardRepository;

    @Autowired
    public AccountTransactionServiceImpl(AccountTransactionRepository transactionRepository,
                                         SupplierCardRepository supplierCardRepository) {
        this.transactionRepository = transactionRepository;
        this.supplierCardRepository = supplierCardRepository;
    }

    @Override
    public AccountTransactionDTO createTransaction(AccountTransactionDTO transactionDTO) {
        log.info("Creating new transaction");

        AccountTransaction transaction = new AccountTransaction();
        transaction.setAmount(transactionDTO.getAmount());
        transaction.setTransactionType(transactionDTO.getTransactionType());
        transaction.setDescription(transactionDTO.getDescription());
        transaction.setTransactionDate(LocalDateTime.now());

        if (transactionDTO.getSupplierCardId() != null) {
            SupplierCard supplierCard = supplierCardRepository
                    .findById(transactionDTO.getSupplierCardId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "SupplierCard", "supplierCardId", transactionDTO.getSupplierCardId()));

            // ── Vérifications métier ──────────────────────────────────
            if (supplierCard.getExpirationDate() != null
                    && supplierCard.getExpirationDate().isBefore(java.time.LocalDate.now())) {
                throw new IllegalStateException("Impossible d'effectuer une transaction sur une carte expirée");
            }

            // ── Mise à jour du solde selon le type ────────────────────
            BigDecimal amount = transactionDTO.getAmount();

            switch (transactionDTO.getTransactionType()) {

                case PURCHASE:
                    // Débite la carte — client uniquement
                    if (supplierCard.getBalance().compareTo(amount) < 0) {
                        throw new IllegalStateException(
                                "Solde insuffisant — disponible: " + supplierCard.getBalance()
                                        + " DT, demandé: " + amount + " DT");
                    }
                    supplierCard.setBalance(supplierCard.getBalance().subtract(amount));
                    break;

                case RECHARGE:
                case MICROCREDIT:
                    // Crédite la carte — pas de déduction du compte
                    supplierCard.setBalance(supplierCard.getBalance().add(amount));
                    break;

                default:
                    throw new IllegalArgumentException("Type inconnu: " + transactionDTO.getTransactionType());
            }


            supplierCardRepository.save(supplierCard);
            transaction.setSupplierCard(supplierCard);
        }

        AccountTransaction savedTransaction = transactionRepository.save(transaction);
        log.info("Transaction created with ID: {}", savedTransaction.getTransactionId());

        return convertToDTO(savedTransaction);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountTransactionDTO getTransactionById(Long id) {
        log.info("Fetching transaction with ID: {}", id);
        AccountTransaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AccountTransaction", "transactionId", id));
        return convertToDTO(transaction);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountTransactionDTO> getAllTransactions() {
        log.info("Fetching all transactions");
        return transactionRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountTransactionDTO> getTransactionsBySupplierCard(Long supplierCardId) {
        log.info("Fetching transactions for supplier card ID: {}", supplierCardId);
        return transactionRepository.findBySupplierCardSupplierCardId(supplierCardId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountTransactionDTO> getTransactionsByType(TransactionType type) {
        log.info("Fetching transactions by type: {}", type);
        return transactionRepository.findByTransactionType(type).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountTransactionDTO> getTransactionsByDateRange(LocalDateTime startDate,
                                                                  LocalDateTime endDate) {
        log.info("Fetching transactions between {} and {}", startDate, endDate);
        return transactionRepository.findByTransactionDateBetween(startDate, endDate).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public AccountTransactionDTO updateTransaction(Long id, AccountTransactionDTO transactionDTO) {
        log.info("Updating transaction with ID: {}", id);

        AccountTransaction existingTransaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AccountTransaction", "transactionId", id));

        existingTransaction.setAmount(transactionDTO.getAmount());
        existingTransaction.setTransactionType(transactionDTO.getTransactionType());
        existingTransaction.setDescription(transactionDTO.getDescription());

        if (transactionDTO.getSupplierCardId() != null) {
            SupplierCard supplierCard = supplierCardRepository
                    .findById(transactionDTO.getSupplierCardId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "SupplierCard", "supplierCardId", transactionDTO.getSupplierCardId()));
            existingTransaction.setSupplierCard(supplierCard);
        }

        AccountTransaction updatedTransaction = transactionRepository.save(existingTransaction);
        log.info("Transaction updated successfully with ID: {}", id);

        return convertToDTO(updatedTransaction);
    }

    @Override
    public void deleteTransaction(Long id) {
        log.info("Deleting transaction with ID: {}", id);
        AccountTransaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AccountTransaction", "transactionId", id));
        transactionRepository.delete(transaction);
        log.info("Transaction deleted successfully with ID: {}", id);
    }

    private AccountTransactionDTO convertToDTO(AccountTransaction transaction) {
        AccountTransactionDTO dto = new AccountTransactionDTO();
        dto.setTransactionId(transaction.getTransactionId());
        dto.setAmount(transaction.getAmount());
        dto.setTransactionType(transaction.getTransactionType());
        dto.setTransactionDate(transaction.getTransactionDate());
        dto.setDescription(transaction.getDescription());
        if (transaction.getSupplierCard() != null) {
            dto.setSupplierCardId(transaction.getSupplierCard().getSupplierCardId());
        }
        return dto;
    }
}
