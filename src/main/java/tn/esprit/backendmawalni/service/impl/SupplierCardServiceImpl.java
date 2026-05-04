package tn.esprit.backendmawalni.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.SupplierCardDTO;
import tn.esprit.backendmawalni.entities.CardAccount;
import tn.esprit.backendmawalni.entities.SupplierCard;
import tn.esprit.backendmawalni.entities.enums.CardStatus;
import tn.esprit.backendmawalni.exceptions.CardAlreadyExistsException;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repository.CardAccountRepository;
import tn.esprit.backendmawalni.repository.SupplierCardRepository;
import tn.esprit.backendmawalni.service.ISupplierCardService;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@Transactional
public class SupplierCardServiceImpl implements ISupplierCardService {

    private static final Logger log = LoggerFactory.getLogger(SupplierCardServiceImpl.class);

    private final SupplierCardRepository cardRepository;
    private final CardAccountRepository accountRepository;

    @Autowired
    public SupplierCardServiceImpl(SupplierCardRepository cardRepository,
                                   CardAccountRepository accountRepository) {
        this.cardRepository = cardRepository;
        this.accountRepository = accountRepository;
    }

    @Override
    public SupplierCardDTO createCard(SupplierCardDTO cardDTO) {
        log.info("Creating new supplier card for account ID: {}", cardDTO.getAccountId());

        // ── One card per account check ────────────────────────────────────────
        if (cardDTO.getAccountId() != null) {
            long existingCards = cardRepository.countByCardAccountAccountId(cardDTO.getAccountId());
            if (existingCards > 0) {
                throw new CardAlreadyExistsException();
            }
        }

        SupplierCard card = new SupplierCard();

        if (cardDTO.getCardNumber() != null) {
            card.setCardNumber(cardDTO.getCardNumber());
        } else {
            card.setCardNumber(generateCardNumber());
        }

        card.setBalance(cardDTO.getBalance());
        card.setStatus(cardDTO.getStatus() != null ? cardDTO.getStatus() : CardStatus.ACTIVE);
        card.setIssueDate(LocalDate.now());
        card.setExpirationDate(LocalDate.now().plusYears(3));

        if (cardDTO.getAccountId() != null) {
            CardAccount account = accountRepository.findById(cardDTO.getAccountId())
                    .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", cardDTO.getAccountId()));
            card.setCardAccount(account);
        }

        SupplierCard savedCard = cardRepository.save(card);
        log.info("Supplier card created with ID: {}", savedCard.getSupplierCardId());

        return convertToDTO(savedCard);
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierCardDTO getCardById(Long id) {
        log.info("Fetching supplier card with ID: {}", id);

        SupplierCard card = cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierCard", "cardId", id));

        return convertToDTO(card);
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierCardDTO getCardByNumber(String cardNumber) {
        log.info("Fetching supplier card with number: {}", cardNumber);

        SupplierCard card = cardRepository.findByCardNumber(cardNumber)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierCard", "cardNumber", cardNumber));

        return convertToDTO(card);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierCardDTO> getAllCards() {
        log.info("Fetching all supplier cards");

        return cardRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public SupplierCardDTO updateCard(Long id, SupplierCardDTO cardDTO) {
        log.info("Updating supplier card with ID: {}", id);

        SupplierCard existingCard = cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierCard", "cardId", id));

        if (cardDTO.getStatus() != null) {
            existingCard.setStatus(cardDTO.getStatus());
        }

        if (cardDTO.getAccountId() != null &&
                (existingCard.getCardAccount() == null ||
                        !cardDTO.getAccountId().equals(existingCard.getCardAccount().getAccountId()))) {
            CardAccount newAccount = accountRepository.findById(cardDTO.getAccountId())
                    .orElseThrow(() -> new ResourceNotFoundException("CardAccount", "accountId", cardDTO.getAccountId()));
            existingCard.setCardAccount(newAccount);
        }

        SupplierCard updatedCard = cardRepository.save(existingCard);
        log.info("Supplier card updated successfully with ID: {}", id);

        return convertToDTO(updatedCard);
    }

    @Override
    public void deleteCard(Long id) {
        log.info("Deleting supplier card with ID: {}", id);

        SupplierCard card = cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierCard", "cardId", id));

      //  if (card.getAccountTransactions() != null && !card.getAccountTransactions().isEmpty()) {            throw new IllegalStateException("Cannot delete card with existing transactions");
        //}

        cardRepository.delete(card);
        log.info("Supplier card deleted successfully with ID: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierCardDTO> getCardsByAccount(Long accountId) {
        log.info("Fetching cards for account ID: {}", accountId);

        return cardRepository.findByCardAccountAccountId(accountId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierCardDTO> getCardsByUser(Long userId) {
        log.info("Fetching active supplier cards for user ID={}", userId);
        // Récupérer tous les CardAccounts de l'utilisateur, puis leurs cartes
        return accountRepository.findAll().stream()
                .filter(a -> a.getUser() != null && a.getUser().getUserId().equals(userId))
                .flatMap(a -> cardRepository.findByCardAccountAccountId(a.getAccountId()).stream())
                .filter(c -> c.getStatus() != null && c.getStatus().name().equals("ACTIVE"))
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierCardDTO> getCardsByStatus(CardStatus status) {
        log.info("Fetching cards with status: {}", status);

        return cardRepository.findByStatus(status).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierCardDTO> getExpiredCards() {
        log.info("Fetching expired cards");

        LocalDate today = LocalDate.now();
        return cardRepository.findExpiredCards(today).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierCardDTO> getCardsExpiringBetween(LocalDate startDate, LocalDate endDate) {
        log.info("Fetching cards expiring between {} and {}", startDate, endDate);

        return cardRepository.findCardsExpiringBetween(startDate, endDate).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Long countCardsByAccount(Long accountId) {
        log.info("Counting cards for account ID: {}", accountId);

        return cardRepository.countByCardAccountAccountId(accountId);
    }

    @Override
    public SupplierCardDTO activateCard(Long cardId) {
        log.info("Activating card with ID: {}", cardId);

        SupplierCard card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierCard", "cardId", cardId));

        if (card.getExpirationDate().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Cannot activate an expired card");
        }

        card.setStatus(CardStatus.ACTIVE);
        SupplierCard updatedCard = cardRepository.save(card);

        log.info("Card activated successfully with ID: {}", cardId);
        return convertToDTO(updatedCard);
    }

    @Override
    public SupplierCardDTO blockCard(Long cardId) {
        log.info("Blocking card with ID: {}", cardId);

        SupplierCard card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierCard", "cardId", cardId));

        card.setStatus(CardStatus.BLOCKED);
        SupplierCard updatedCard = cardRepository.save(card);

        log.info("Card blocked successfully with ID: {}", cardId);
        return convertToDTO(updatedCard);
    }

    @Override
    public SupplierCardDTO renewCard(Long cardId) {
        log.info("Renewing card with ID: {}", cardId);

        SupplierCard oldCard = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierCard", "cardId", cardId));

        SupplierCard newCard = new SupplierCard();
        newCard.setCardNumber(generateCardNumber());
        newCard.setCardAccount(oldCard.getCardAccount());
        newCard.setBalance(oldCard.getBalance());
        newCard.setStatus(CardStatus.ACTIVE);
        newCard.setIssueDate(LocalDate.now());
        newCard.setExpirationDate(LocalDate.now().plusYears(3));

        oldCard.setStatus(CardStatus.EXPIRED);
        cardRepository.save(oldCard);

        SupplierCard savedNewCard = cardRepository.save(newCard);

        log.info("Card renewed successfully. Old card ID: {}, New card ID: {}", cardId, savedNewCard.getSupplierCardId());
        return convertToDTO(savedNewCard);
    }

    private SupplierCardDTO convertToDTO(SupplierCard card) {
        SupplierCardDTO dto = new SupplierCardDTO();
        dto.setSupplierCardId(card.getSupplierCardId());
        dto.setCardNumber(card.getCardNumber());
        dto.setBalance(card.getBalance());
        dto.setStatus(card.getStatus());
        dto.setIssueDate(card.getIssueDate());
        dto.setExpirationDate(card.getExpirationDate());

        if (card.getCardAccount() != null) {
            dto.setAccountId(card.getCardAccount().getAccountId());
            dto.setAccountNumber(card.getCardAccount().getAccountNumber());
        }

        dto.setIsExpired(card.getExpirationDate().isBefore(LocalDate.now()));

        return dto;
    }

    private String generateCardNumber() {
        Random random = new Random();
        StringBuilder cardNumber = new StringBuilder("4532");

        for (int i = 0; i < 12; i++) {
            if (i > 0 && i % 4 == 0) {
                cardNumber.append("-");
            }
            cardNumber.append(random.nextInt(10));
        }

        return cardNumber.toString();
    }
}