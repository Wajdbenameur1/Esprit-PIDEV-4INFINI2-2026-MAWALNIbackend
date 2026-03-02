package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.dto.SupplierCardDTO;
import tn.esprit.backendmawalni.entities.enums.CardStatus;

import java.time.LocalDate;
import java.util.List;

public interface ISupplierCardService {

    // CRUD
    SupplierCardDTO createCard(SupplierCardDTO cardDTO);
    SupplierCardDTO getCardById(Long id);
    SupplierCardDTO getCardByNumber(String cardNumber);
    List<SupplierCardDTO> getAllCards();
    SupplierCardDTO updateCard(Long id, SupplierCardDTO cardDTO);
    void deleteCard(Long id);

    // Requêtes métier
    List<SupplierCardDTO> getCardsByAccount(Long accountId);
    List<SupplierCardDTO> getCardsByUser(Long userId);
    List<SupplierCardDTO> getCardsByStatus(CardStatus status);
    List<SupplierCardDTO> getExpiredCards();
    List<SupplierCardDTO> getCardsExpiringBetween(LocalDate startDate, LocalDate endDate);
    Long countCardsByAccount(Long accountId);

    // Gestion de carte
    SupplierCardDTO activateCard(Long cardId);
    SupplierCardDTO blockCard(Long cardId);
    SupplierCardDTO renewCard(Long cardId);
}