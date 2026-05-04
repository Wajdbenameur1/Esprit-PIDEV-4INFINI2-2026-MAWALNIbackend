package tn.esprit.backendmawalni.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.CardAccountDTO;
import tn.esprit.backendmawalni.entities.CardAccount;
import tn.esprit.backendmawalni.entities.SupplierCard;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;
import tn.esprit.backendmawalni.exceptions.AccountAlreadyExistsException;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repository.CardAccountRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ICardAccountService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CardAccountServiceImpl implements ICardAccountService {

    private static final Logger log = LoggerFactory.getLogger(CardAccountServiceImpl.class);

    private final CardAccountRepository accountRepository;
    private final UserRepository userRepository;

    @Autowired
    public CardAccountServiceImpl(CardAccountRepository accountRepository,
                                  UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @Override
    public CardAccountDTO createAccount(CardAccountDTO accountDTO) {
        log.info("Creating new virtual card account");

        // ── One account per user check ────────────────────────────────────────
        if (accountDTO.getUserId() != null) {
            boolean alreadyExists = accountRepository.findAll().stream()
                    .anyMatch(a -> a.getUser() != null && a.getUser().getUserId().equals(accountDTO.getUserId()));
            if (alreadyExists) {
                throw new AccountAlreadyExistsException();
            }
        }

        CardAccount account = new CardAccount();
        account.setAccountNumber(accountDTO.getAccountNumber());
        account.setCreatedAt(LocalDateTime.now());
        account.setStatus(accountDTO.getStatus() != null ? accountDTO.getStatus() : AccountStatus.ACTIVE);
        account.setBalance(BigDecimal.ZERO);

        if (accountDTO.getUserId() != null) {
            User user = userRepository.findById(accountDTO.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "userId", accountDTO.getUserId()));
            account.setUser(user);
        }

        // Photo de référence si fournie à la création
        if (accountDTO.getReferencePhoto() != null && !accountDTO.getReferencePhoto().isEmpty()) {
            String base64 = accountDTO.getReferencePhoto();
            if (base64.contains(",")) base64 = base64.split(",")[1];
            account.setReferencePhoto(Base64.getDecoder().decode(base64));
        }

        CardAccount saved = accountRepository.save(account);
        log.info("Virtual card account created with ID: {}", saved.getAccountId());
        return convertToDTO(saved);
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

        CardAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", id));

        if (accountDTO.getStatus() != null) {
            account.setStatus(accountDTO.getStatus());
        }

        CardAccount updated = accountRepository.save(account);
        log.info("Card account updated with ID: {}", id);
        return convertToDTO(updated);
    }

    @Override
    public void deleteAccount(Long id) {
        log.info("Deleting card account with ID: {}", id);

        CardAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", id));

        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException(
                    "Impossible de supprimer un compte avec un solde non nul (" + account.getBalance() + " DT)");
        }

        if (account.getStatus() != AccountStatus.CLOSED) {
            throw new IllegalStateException(
                    "Impossible de supprimer un compte actif — passez-le en CLOSED d'abord");
        }

        accountRepository.delete(account);
        log.info("Card account deleted with ID: {}", id);
    }

    // ── Photo de référence ────────────────────────────────────────────────────

    @Override
    public void uploadPhoto(Long accountId, String base64Photo) {
        log.info("Uploading reference photo for account ID: {}", accountId);

        CardAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", accountId));

        // Supprime le préfixe data:image/jpeg;base64, si présent
        String base64 = base64Photo;
        if (base64.contains(",")) base64 = base64.split(",")[1];

        account.setReferencePhoto(Base64.getDecoder().decode(base64));
        accountRepository.save(account);
        log.info("Reference photo saved for account ID: {}", accountId);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getPhoto(Long accountId) {
        log.info("Fetching reference photo for account ID: {}", accountId);

        CardAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", accountId));

        if (account.getReferencePhoto() == null) {
            throw new IllegalStateException("Aucune photo de référence pour ce compte");
        }

        return account.getReferencePhoto();
    }

    // ── Requêtes métier ───────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<CardAccountDTO> getAccountsByUser(Long userId) {
        return accountRepository.findAll().stream()
                .filter(a -> a.getUser() != null && a.getUser().getUserId().equals(userId))
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardAccountDTO> getAccountsByStatus(AccountStatus status) {
        return accountRepository.findByStatus(status).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardAccountDTO> getAccountsWithBalanceGreaterThan(BigDecimal minBalance) {
        return accountRepository.findByBalanceGreaterThan(minBalance).stream()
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

    // ── Opérations virtuelles ─────────────────────────────────────────────────

    @Override
    public CardAccountDTO creditFromTransaction(Long accountId, BigDecimal amount) {
        log.info("Crediting {} DT to virtual account ID: {}", amount, accountId);

        CardAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", accountId));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Le compte doit être ACTIVE pour recevoir un crédit virtuel");
        }

        account.setBalance(account.getBalance().add(amount));
        return convertToDTO(accountRepository.save(account));
    }

    @Override
    public CardAccountDTO debitFromTransaction(Long accountId, BigDecimal amount) {
        log.info("Debiting {} DT from virtual account ID: {}", amount, accountId);

        CardAccount account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", accountId));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalStateException("Le compte doit être ACTIVE pour effectuer un achat virtuel");
        }

        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException(
                    "Solde insuffisant — disponible: " + account.getBalance() + " DT, demandé: " + amount + " DT");
        }

        account.setBalance(account.getBalance().subtract(amount));
        return convertToDTO(accountRepository.save(account));
    }

    // ── One-account-per-user check ────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUserId(Long userId) {
        return accountRepository.findAll().stream()
                .anyMatch(a -> a.getUser() != null && a.getUser().getUserId().equals(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> checkExistingForUser(Long userId) {
        java.util.Map<String, Object> result = new java.util.LinkedHashMap<>();

        java.util.Optional<CardAccount> accountOpt = accountRepository.findAll().stream()
                .filter(a -> a.getUser() != null && a.getUser().getUserId().equals(userId))
                .findFirst();

        boolean hasAccount = accountOpt.isPresent();
        result.put("hasAccount", hasAccount);
        result.put("accountStatus", hasAccount ? accountOpt.get().getStatus().name() : null);

        boolean hasCard = false;
        String cardStatus = null;
        if (hasAccount) {
            java.util.List<SupplierCard> cards = accountOpt.get().getSupplierCards();
            hasCard = cards != null && !cards.isEmpty();
            if (hasCard) {
                cardStatus = cards.get(0).getStatus().name();
            }
        }
        result.put("hasCard", hasCard);
        result.put("cardStatus", cardStatus);

        return result;
    }

    // ── Conversion entité → DTO ───────────────────────────────────────────────

    private CardAccountDTO convertToDTO(CardAccount account) {
        CardAccountDTO dto = new CardAccountDTO();
        dto.setAccountId(account.getAccountId());
        dto.setAccountNumber(account.getAccountNumber());
        dto.setBalance(account.getBalance());
        dto.setStatus(account.getStatus());
        dto.setCreatedAt(account.getCreatedAt());
        if (account.getUser() != null) {
            dto.setUserId(account.getUser().getUserId());
        }
        // On n'inclut PAS la photo dans le DTO standard (trop lourd)
        // Elle est servie via GET /api/card-accounts/{id}/photo
        return dto;
    }
}