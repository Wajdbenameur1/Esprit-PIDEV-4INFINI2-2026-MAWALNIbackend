package tn.esprit.backendmawalni.services.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.CardAccountDTO;
import tn.esprit.backendmawalni.entities.CardAccount;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repositories.CardAccountRepository;
import tn.esprit.backendmawalni.repositories.UserRepository;
import tn.esprit.backendmawalni.services.ICardAccountService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class CardAccountServiceImpl implements ICardAccountService {

    private static final Logger log = LoggerFactory.getLogger(CardAccountServiceImpl.class);

    private final CardAccountRepository accountRepository;
    private final UserRepository userRepository; // ✅ AJOUTÉ

    @Autowired
    public CardAccountServiceImpl(CardAccountRepository accountRepository,
                                  UserRepository userRepository) { // ✅ AJOUTÉ
        this.accountRepository = accountRepository;
        this.userRepository = userRepository; // ✅ AJOUTÉ
    }

    @Override // ✅ Un seul @Override (suppression du doublon)
    public CardAccountDTO createAccount(CardAccountDTO accountDTO) {
        log.info("Creating new card account");
        CardAccount account = new CardAccount();

        if (accountDTO.getAccountNumber() != null) {
            account.setAccountNumber(accountDTO.getAccountNumber());
        } else {
            account.setAccountNumber(generateAccountNumber());
        }

        account.setCreatedAt(LocalDateTime.now());
        account.setStatus(accountDTO.getStatus() != null ? accountDTO.getStatus() : AccountStatus.ACTIVE);
        account.setBalance(accountDTO.getBalance() != null ? accountDTO.getBalance() : BigDecimal.ZERO);

        // Assignation du User (optionnel pour les tests)
        if (accountDTO.getUserId() != null) {
            User user = userRepository.findById(accountDTO.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "userId", accountDTO.getUserId()));
            account.setUser(user);
        }

        CardAccount savedAccount = accountRepository.save(account);
        log.info("Card account created successfully with ID: {}", savedAccount.getAccountId());
        return convertToDTO(savedAccount);
    }

    @Override
    @Transactional(readOnly = true)
    public CardAccountDTO getAccountById(Long id) {
        log.info("Fetching card account with ID: {}", id);

        CardAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", id));

        return convertToDTO(account);
    }

    @Override
    @Transactional(readOnly = true)
    public CardAccountDTO getAccountByNumber(String accountNumber) {
        log.info("Fetching card account with number: {}", accountNumber);

        CardAccount account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountNumber", accountNumber));

        return convertToDTO(account);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardAccountDTO> getAllAccounts() {
        log.info("Fetching all card accounts");

        return accountRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public CardAccountDTO updateAccount(Long id, CardAccountDTO accountDTO) {
        log.info("Updating card account with ID: {}", id);

        CardAccount existingAccount = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", id));

        if (accountDTO.getStatus() != null) {
            existingAccount.setStatus(accountDTO.getStatus());
        }

        CardAccount updatedAccount = accountRepository.save(existingAccount);
        log.info("Card account updated successfully with ID: {}", id);

        return convertToDTO(updatedAccount);
    }

    @Override
    public void deleteAccount(Long id) {
        log.info("Deleting card account with ID: {}", id);

        CardAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", id));

        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException("Cannot delete account with non-zero balance");
        }

        accountRepository.delete(account);
        log.info("Card account deleted successfully with ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardAccountDTO> getAccountsByUser(Long userId) {
        log.info("Fetching accounts for user ID: {}", userId);
        return accountRepository.findAll().stream()
                .filter(a -> a.getUser() != null && a.getUser().getUserId().equals(userId))
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardAccountDTO> getAccountsByStatus(AccountStatus status) {
        log.info("Fetching accounts with status: {}", status);

        return accountRepository.findByStatus(status).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardAccountDTO> getAccountsWithBalanceGreaterThan(BigDecimal balance) {
        log.info("Fetching accounts with balance greater than: {}", balance);

        return accountRepository.findByBalanceGreaterThan(balance).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Long countAccountsByUser(Long userId) {
        return accountRepository.findAll().stream()
                .filter(a -> a.getUser() != null && a.getUser().getUserId().equals(userId))
                .count();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalBalanceByUser(Long userId) {
        return accountRepository.findAll().stream()
                .filter(a -> a.getUser() != null && a.getUser().getUserId().equals(userId))
                .map(CardAccount::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public CardAccountDTO deposit(Long accountId, BigDecimal amount) {
        log.info("Depositing {} to account ID: {}", amount, accountId);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }

        CardAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", accountId));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Cannot deposit to inactive account");
        }

        account.setBalance(account.getBalance().add(amount));
        CardAccount updatedAccount = accountRepository.save(account);

        log.info("Deposit successful. New balance: {}", updatedAccount.getBalance());
        return convertToDTO(updatedAccount);
    }

    @Override
    public CardAccountDTO withdraw(Long accountId, BigDecimal amount) {
        log.info("Withdrawing {} from account ID: {}", amount, accountId);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }

        CardAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", accountId));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Cannot withdraw from inactive account");
        }

        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient balance");
        }

        account.setBalance(account.getBalance().subtract(amount));
        CardAccount updatedAccount = accountRepository.save(account);

        log.info("Withdrawal successful. New balance: {}", updatedAccount.getBalance());
        return convertToDTO(updatedAccount);
    }

    @Override
    public CardAccountDTO transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {
        log.info("Transferring {} from account {} to account {}", amount, fromAccountId, toAccountId);

        withdraw(fromAccountId, amount);
        deposit(toAccountId, amount);

        log.info("Transfer successful");
        return getAccountById(fromAccountId);
    }

    private CardAccountDTO convertToDTO(CardAccount account) {
        CardAccountDTO dto = new CardAccountDTO();
        dto.setAccountId(account.getAccountId());
        dto.setAccountNumber(account.getAccountNumber());
        dto.setBalance(account.getBalance());
        dto.setStatus(account.getStatus());
        dto.setCreatedAt(account.getCreatedAt());

        // ✅ AJOUTÉ : retourner le userId dans la réponse
        if (account.getUser() != null) {
            dto.setUserId(account.getUser().getUserId());
        }

        return dto;
    }

    private String generateAccountNumber() {
        return "ACC-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
    }
}