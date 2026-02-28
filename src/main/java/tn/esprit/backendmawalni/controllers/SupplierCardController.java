package tn.esprit.backendmawalni.controllers;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.SupplierCardDTO;
import tn.esprit.backendmawalni.entities.enums.CardStatus;
import tn.esprit.backendmawalni.services.ISupplierCardService;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/supplier-cards")   // ← corrigé (était /api/cards)
@CrossOrigin(origins = "*")
public class SupplierCardController {

    private static final Logger log = LoggerFactory.getLogger(SupplierCardController.class);

    private final ISupplierCardService cardService;

    @Autowired
    public SupplierCardController(ISupplierCardService cardService) {
        this.cardService = cardService;
    }

    // ── Gestion des erreurs de validation ─────────────────────────────────────
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            errors.put(field, message);
        });
        return errors;
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<SupplierCardDTO> createCard(
            @Valid @RequestBody SupplierCardDTO cardDTO) {
        log.info("REST request to create supplier card");
        SupplierCardDTO createdCard = cardService.createCard(cardDTO);
        return new ResponseEntity<>(createdCard, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<SupplierCardDTO>> getAllCards() {
        log.info("REST request to get all cards");
        List<SupplierCardDTO> cards = cardService.getAllCards();
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SupplierCardDTO> getCardById(@PathVariable Long id) {
        log.info("REST request to get card with ID: {}", id);
        SupplierCardDTO card = cardService.getCardById(id);
        return ResponseEntity.ok(card);
    }

    @GetMapping("/number/{cardNumber}")
    public ResponseEntity<SupplierCardDTO> getCardByNumber(@PathVariable String cardNumber) {
        log.info("REST request to get card with number: {}", cardNumber);
        SupplierCardDTO card = cardService.getCardByNumber(cardNumber);
        return ResponseEntity.ok(card);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SupplierCardDTO> updateCard(
            @PathVariable Long id,
            @Valid @RequestBody SupplierCardDTO cardDTO) {
        log.info("REST request to update card with ID: {}", id);
        SupplierCardDTO updatedCard = cardService.updateCard(id, cardDTO);
        return ResponseEntity.ok(updatedCard);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteCard(@PathVariable Long id) {
        log.info("REST request to delete card with ID: {}", id);
        cardService.deleteCard(id);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Carte supprimée avec succès");
        response.put("cardId", id.toString());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<SupplierCardDTO>> getCardsByAccount(@PathVariable Long accountId) {
        log.info("REST request to get cards for account ID: {}", accountId);
        List<SupplierCardDTO> cards = cardService.getCardsByAccount(accountId);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/by-account/{accountId}")   // ← alias pour le frontend Angular
    public ResponseEntity<List<SupplierCardDTO>> getCardsByAccountAlias(@PathVariable Long accountId) {
        log.info("REST request to get cards for account ID (alias): {}", accountId);
        List<SupplierCardDTO> cards = cardService.getCardsByAccount(accountId);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<SupplierCardDTO>> getCardsByStatus(@PathVariable CardStatus status) {
        log.info("REST request to get cards with status: {}", status);
        List<SupplierCardDTO> cards = cardService.getCardsByStatus(status);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/expired")
    public ResponseEntity<List<SupplierCardDTO>> getExpiredCards() {
        log.info("REST request to get expired cards");
        List<SupplierCardDTO> cards = cardService.getExpiredCards();
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/expiring-between")
    public ResponseEntity<List<SupplierCardDTO>> getCardsExpiringBetween(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        log.info("REST request to get cards expiring between {} and {}", startDate, endDate);
        List<SupplierCardDTO> cards = cardService.getCardsExpiringBetween(startDate, endDate);
        return ResponseEntity.ok(cards);
    }

    @PutMapping("/{cardId}/activate")
    public ResponseEntity<SupplierCardDTO> activateCard(@PathVariable Long cardId) {
        log.info("REST request to activate card with ID: {}", cardId);
        SupplierCardDTO card = cardService.activateCard(cardId);
        return ResponseEntity.ok(card);
    }

    @PutMapping("/{cardId}/block")
    public ResponseEntity<SupplierCardDTO> blockCard(@PathVariable Long cardId) {
        log.info("REST request to block card with ID: {}", cardId);
        SupplierCardDTO card = cardService.blockCard(cardId);
        return ResponseEntity.ok(card);
    }

    @PostMapping("/{cardId}/renew")
    public ResponseEntity<SupplierCardDTO> renewCard(@PathVariable Long cardId) {
        log.info("REST request to renew card with ID: {}", cardId);
        SupplierCardDTO card = cardService.renewCard(cardId);
        return ResponseEntity.ok(card);
    }
}