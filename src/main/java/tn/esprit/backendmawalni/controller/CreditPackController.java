package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.ApiResponse;
import tn.esprit.backendmawalni.dto.SupplierCardDTO;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.entities.enums.CardStatus;
import tn.esprit.backendmawalni.service.CreditPackService;
import tn.esprit.backendmawalni.service.ISupplierCardService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/credit-packs")
@RequiredArgsConstructor
public class CreditPackController {

    private final CreditPackService creditPackService;

    // ─── GET ALL ───
    @GetMapping
    public ResponseEntity<List<CreditPack>> getAll() {
        List<CreditPack> packs = creditPackService.getAll();
        return ResponseEntity.ok(packs);
    }

    // ─── GET BY ID ───
    @GetMapping("/{id}")
    public ResponseEntity<CreditPack> getById(@PathVariable Long id) {
        CreditPack pack = creditPackService.getById(id);
        if (pack != null) {
            return ResponseEntity.ok(pack);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── CREATE ───
    @PostMapping
    public ResponseEntity<CreditPack> create(@RequestBody CreditPack pack) {
        CreditPack created = creditPackService.create(pack);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // ─── UPDATE ───
    @PutMapping("/{id}")
    public ResponseEntity<CreditPack> update(@PathVariable Long id, @RequestBody CreditPack pack) {
        CreditPack updated = creditPackService.update(id, pack);
        if (updated != null) {
            return ResponseEntity.ok(updated);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── DELETE ───
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        boolean deleted = creditPackService.delete(id);
        if (deleted) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @RestController
    @RequestMapping("/api/supplier-cards")
    @CrossOrigin(origins = "*")
    public static class SupplierCardController {

        private static final Logger log = LoggerFactory.getLogger(SupplierCardController.class);
        private final ISupplierCardService cardService;

        @Autowired
        public SupplierCardController(ISupplierCardService cardService) {
            this.cardService = cardService;
        }

        @PostMapping
        public ResponseEntity<ApiResponse<SupplierCardDTO>> createCard(
                @Valid @RequestBody SupplierCardDTO cardDTO) {
            log.info("REST request to create supplier card");
            SupplierCardDTO created = cardService.createCard(cardDTO);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.success(created, "Carte créée avec succès"));
        }

        @GetMapping
        public ResponseEntity<ApiResponse<List<SupplierCardDTO>>> getAllCards() {
            log.info("REST request to get all cards");
            List<SupplierCardDTO> cards = cardService.getAllCards();
            return ResponseEntity.ok(ApiResponse.success(cards, cards.size() + " carte(s) trouvée(s)"));
        }

        @GetMapping("/{id}")
        public ResponseEntity<ApiResponse<SupplierCardDTO>> getCardById(@PathVariable Long id) {
            log.info("REST request to get card with ID: {}", id);
            return ResponseEntity.ok(ApiResponse.success(cardService.getCardById(id)));
        }

        @GetMapping("/number/{cardNumber}")
        public ResponseEntity<ApiResponse<SupplierCardDTO>> getCardByNumber(@PathVariable String cardNumber) {
            log.info("REST request to get card with number: {}", cardNumber);
            return ResponseEntity.ok(ApiResponse.success(cardService.getCardByNumber(cardNumber)));
        }

        @PutMapping("/{id}")
        public ResponseEntity<ApiResponse<SupplierCardDTO>> updateCard(
                @PathVariable Long id,
                @Valid @RequestBody SupplierCardDTO cardDTO) {
            log.info("REST request to update card with ID: {}", id);
            return ResponseEntity.ok(ApiResponse.success(cardService.updateCard(id, cardDTO), "Carte mise à jour avec succès"));
        }

        @DeleteMapping("/{id}")
        public ResponseEntity<ApiResponse<Void>> deleteCard(@PathVariable Long id) {
            log.info("REST request to delete card with ID: {}", id);
            cardService.deleteCard(id);
            return ResponseEntity.ok(ApiResponse.success(null, "Carte supprimée avec succès"));
        }

        @GetMapping("/account/{accountId}")
        public ResponseEntity<ApiResponse<List<SupplierCardDTO>>> getCardsByAccount(@PathVariable Long accountId) {
            log.info("REST request to get cards for account ID: {}", accountId);
            return ResponseEntity.ok(ApiResponse.success(cardService.getCardsByAccount(accountId)));
        }

        @GetMapping("/by-account/{accountId}")
        public ResponseEntity<ApiResponse<List<SupplierCardDTO>>> getCardsByAccountAlias(@PathVariable Long accountId) {
            log.info("REST request to get cards for account ID (alias): {}", accountId);
            return ResponseEntity.ok(ApiResponse.success(cardService.getCardsByAccount(accountId)));
        }

        @GetMapping("/status/{status}")
        public ResponseEntity<ApiResponse<List<SupplierCardDTO>>> getCardsByStatus(@PathVariable CardStatus status) {
            log.info("REST request to get cards with status: {}", status);
            return ResponseEntity.ok(ApiResponse.success(cardService.getCardsByStatus(status)));
        }

        @GetMapping("/expired")
        public ResponseEntity<ApiResponse<List<SupplierCardDTO>>> getExpiredCards() {
            log.info("REST request to get expired cards");
            return ResponseEntity.ok(ApiResponse.success(cardService.getExpiredCards()));
        }

        @GetMapping("/expiring-between")
        public ResponseEntity<ApiResponse<List<SupplierCardDTO>>> getCardsExpiringBetween(
                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
            log.info("REST request to get cards expiring between {} and {}", startDate, endDate);
            return ResponseEntity.ok(ApiResponse.success(cardService.getCardsExpiringBetween(startDate, endDate)));
        }

        @PutMapping("/{cardId}/activate")
        public ResponseEntity<ApiResponse<SupplierCardDTO>> activateCard(@PathVariable Long cardId) {
            log.info("REST request to activate card with ID: {}", cardId);
            return ResponseEntity.ok(ApiResponse.success(cardService.activateCard(cardId), "Carte activée avec succès"));
        }

        @PutMapping("/{cardId}/block")
        public ResponseEntity<ApiResponse<SupplierCardDTO>> blockCard(@PathVariable Long cardId) {
            log.info("REST request to block card with ID: {}", cardId);
            return ResponseEntity.ok(ApiResponse.success(cardService.blockCard(cardId), "Carte bloquée avec succès"));
        }

        @PostMapping("/{cardId}/renew")
        public ResponseEntity<ApiResponse<SupplierCardDTO>> renewCard(@PathVariable Long cardId) {
            log.info("REST request to renew card with ID: {}", cardId);
            return ResponseEntity.ok(ApiResponse.success(cardService.renewCard(cardId), "Carte renouvelée avec succès"));
        }
    }
}
