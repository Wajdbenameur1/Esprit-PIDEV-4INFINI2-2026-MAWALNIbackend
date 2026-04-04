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
import tn.esprit.backendmawalni.service.ICashbackService;
import tn.esprit.backendmawalni.service.ITrustScoreService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class AccountTransactionServiceImpl implements IAccountTransactionService {

    private static final Logger log = LoggerFactory.getLogger(AccountTransactionServiceImpl.class);

    private final AccountTransactionRepository transactionRepository;
    private final SupplierCardRepository supplierCardRepository;
    private final ITrustScoreService trustScoreService;
    private final ICashbackService cashbackService;

    @Autowired
    public AccountTransactionServiceImpl(AccountTransactionRepository transactionRepository,
                                         SupplierCardRepository supplierCardRepository,
                                         ITrustScoreService trustScoreService,
                                         ICashbackService cashbackService) {
        this.transactionRepository = transactionRepository;
        this.supplierCardRepository = supplierCardRepository;
        this.trustScoreService = trustScoreService;
        this.cashbackService = cashbackService;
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
            transaction.setSupplierCard(supplierCard);
        }

        AccountTransaction savedTransaction = transactionRepository.save(transaction);
        log.info("Transaction created with ID: {}", savedTransaction.getTransactionId());

        if (savedTransaction.getSupplierCard() != null) {
            trustScoreService.updateTrustScore(savedTransaction.getSupplierCard());
            cashbackService.applyCashback(savedTransaction);
        }

        return convertToDTO(savedTransaction);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountTransactionDTO getTransactionById(Long id) {
        log.info("Fetching transaction with ID: {}", id);
        AccountTransaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AccountTransaction", "transactionId", id));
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
        AccountTransaction existing = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AccountTransaction", "transactionId", id));

        existing.setAmount(transactionDTO.getAmount());
        existing.setTransactionType(transactionDTO.getTransactionType());
        existing.setDescription(transactionDTO.getDescription());

        if (transactionDTO.getSupplierCardId() != null) {
            SupplierCard supplierCard = supplierCardRepository
                    .findById(transactionDTO.getSupplierCardId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "SupplierCard", "supplierCardId", transactionDTO.getSupplierCardId()));
            existing.setSupplierCard(supplierCard);
        }

        AccountTransaction updated = transactionRepository.save(existing);
        log.info("Transaction updated successfully with ID: {}", id);
        return convertToDTO(updated);
    }

    @Override
    public void deleteTransaction(Long id) {
        log.info("Deleting transaction with ID: {}", id);
        AccountTransaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AccountTransaction", "transactionId", id));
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