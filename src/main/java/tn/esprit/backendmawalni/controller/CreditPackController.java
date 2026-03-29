package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CreditPackCreationDTO;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.entities.PackFieldDefinition;
import tn.esprit.backendmawalni.entities.PackRequiredDocument;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
import tn.esprit.backendmawalni.repository.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/credit-packs")
@RequiredArgsConstructor
public class CreditPackController {

    private final CreditPackRepository           packRepo;
    private final PackFieldDefinitionRepository  fieldRepo;
    private final PackRequiredDocumentRepository docRepo;
    private final ProjectRepository              projectRepo;
    private final RevenueRepository              revenueRepo;
    private final DocumentRepository             documentRepo;
    private final UserRepository                 userRepo;

    // ─── GET ALL ───
    @GetMapping
    public List<CreditPack> getAll() {
        return packRepo.findAll();
    }

    // ─── GET BY ID ───
    @GetMapping("/{id}")
    public ResponseEntity<CreditPack> getById(@PathVariable Long id) {
        return packRepo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ─── PREVIEW MONTANT MAX ───
    // Calcule en temps réel : salaire_user × maxRatioOnSalary × 5
    // Appelé dès que le client sélectionne un pack, AVANT soumission
    @GetMapping("/{id}/preview-amount")
    public ResponseEntity<?> previewAmount(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        CreditPack pack = packRepo.findById(id).orElse(null);
        if (pack == null) {
            return ResponseEntity.notFound().build();
        }

        User user = userRepo.findByEmail(userDetails.getUsername()).orElse(null);
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Utilisateur introuvable"));
        }

        // Salaire non renseigné dans le profil
        if (user.getSalary() == null || user.getSalary() <= 0) {
            return ResponseEntity.ok(Map.of(
                    "calculatedMaxAmount", 0.0,
                    "warning", "Votre salaire n'est pas renseigné dans votre profil."
            ));
        }

        if (pack.getMaxRatioOnSalary() == null) {
            return ResponseEntity.ok(Map.of(
                    "calculatedMaxAmount", 0.0,
                    "warning", "Le ratio de ce pack n'est pas configuré."
            ));
        }

        // Formule : salaire × maxRatioOnSalary × 5
        double amount = user.getSalary() * pack.getMaxRatioOnSalary() * 5;

        return ResponseEntity.ok(Map.of(
                "calculatedMaxAmount", amount,
                "salary",              user.getSalary(),
                "ratio",               pack.getMaxRatioOnSalary(),
                "warning",             ""
        ));
    }

    // ─── CREATE ───
    @PostMapping
    public ResponseEntity<CreditPack> create(@RequestBody CreditPackCreationDTO dto) {
        if (dto.getName() == null || dto.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(null);
        }

        CreditPack pack = new CreditPack();
        pack.setName(dto.getName());
        pack.setSector(dto.getSector());
        pack.setDescription(dto.getDescription());
        pack.setMaxRatioOnSalary(dto.getMaxRatioOnSalary());
        CreditPack savedPack = packRepo.save(pack);

        if (dto.getFields() != null && !dto.getFields().isEmpty()) {
            dto.getFields().forEach(name -> {
                PackFieldDefinition field = new PackFieldDefinition();
                field.setFieldKey(name.toLowerCase().replaceAll("\\s+", "_"));
                field.setLabel(name);
                field.setFieldType("TEXT");
                field.setRequired(true);
                field.setCreditPack(savedPack);
                fieldRepo.save(field);
            });
        }

        if (dto.getRequiredDocuments() != null && !dto.getRequiredDocuments().isEmpty()) {
            dto.getRequiredDocuments().forEach(type -> {
                PackRequiredDocument doc = new PackRequiredDocument();
                doc.setDocumentType(DocumentType.valueOf(type));
                doc.setCreditPack(savedPack);
                docRepo.save(doc);
            });
        }

        return ResponseEntity.status(201).body(savedPack);
    }

    // ─── UPDATE ───
    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<CreditPack> update(@PathVariable Long id, @RequestBody CreditPackCreationDTO dto) {
        return packRepo.findById(id).map(existing -> {

            existing.setName(dto.getName());
            existing.setSector(dto.getSector());
            existing.setDescription(dto.getDescription());
            existing.setMaxRatioOnSalary(dto.getMaxRatioOnSalary());
            CreditPack updated = packRepo.save(existing);

            fieldRepo.deleteByPackId(id);
            if (dto.getFields() != null) {
                dto.getFields().forEach(name -> {
                    PackFieldDefinition field = new PackFieldDefinition();
                    field.setFieldKey(name.toLowerCase().replaceAll("\\s+", "_"));
                    field.setLabel(name);
                    field.setFieldType("TEXT");
                    field.setRequired(true);
                    field.setCreditPack(updated);
                    fieldRepo.save(field);
                });
            }

            docRepo.deleteByPackId(id);
            if (dto.getRequiredDocuments() != null) {
                dto.getRequiredDocuments().forEach(type -> {
                    PackRequiredDocument doc = new PackRequiredDocument();
                    doc.setDocumentType(DocumentType.valueOf(type));
                    doc.setCreditPack(updated);
                    docRepo.save(doc);
                });
            }

            return ResponseEntity.ok(updated);
        }).orElse(ResponseEntity.notFound().build());
    }

    // ─── DELETE ───
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!packRepo.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        List<Long> projectIds = projectRepo.findProjectIdsByPackId(id);

        for (Long projectId : projectIds) {
            revenueRepo.deleteByProjectId(projectId);
            documentRepo.deleteByProjectId(projectId);
        }

        projectRepo.deleteByPackId(id);
        fieldRepo.deleteByPackId(id);
        docRepo.deleteByPackId(id);
        packRepo.deleteById(id);

        return ResponseEntity.noContent().build();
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
