package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CreditPackCreationDTO;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.entities.PackFieldDefinition;
import tn.esprit.backendmawalni.entities.PackRequiredDocument;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
import tn.esprit.backendmawalni.repository.*;

import java.util.List;
import java.util.Map;

/**
 * Contrôleur REST pour la gestion des CreditPacks.
 *
 * ── Changements ────────────────────────────────────────────────────────────
 *  • Nouvelle formule preview :
 *      maxAmount = guarantorAmount × maxRatioOnSalary × 5
 *
 *    Le coefficient × 5 rend le crédit réaliste :
 *      - Garant = salaire mensuel 3 000 DT, ratio 0.40 → 3000 × 0.40 × 5 = 6 000 DT
 *      - Garant = terrain 50 000 DT, ratio 0.40 → 50000 × 0.40 × 5 = 100 000 DT
 *
 *  • Le justificatif garant n'est plus un document séparé côté backend.
 *    L'admin sélectionne les types de documents voulus (GUARANT_SALARY_SLIP,
 *    GUARANT_CONTRACT, PROPERTY_TITLE...) parmi les documents requis du pack.
 *    Ils sont stockés exactement comme les autres documents.
 * ───────────────────────────────────────────────────────────────────────────
 */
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

    /** Coefficient multiplicateur : rend le montant accordable réaliste. */
    private static final double CREDIT_MULTIPLIER = 5.0;

    // ─── GET ALL ─────────────────────────────────────────────────────────────
    @GetMapping
    public List<CreditPack> getAll() {
        return packRepo.findAll();
    }

    // ─── GET BY ID ───────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<CreditPack> getById(@PathVariable Long id) {
        return packRepo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ─── CHECK NOM ───────────────────────────────────────────────────────────
    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> existsByName(@PathVariable String name) {
        return ResponseEntity.ok(packRepo.existsByName(name.trim()));
    }

    // ─── PREVIEW MONTANT MAX ─────────────────────────────────────────────────
    /**
     * Calcule en temps réel le montant maximum accordable.
     *
     * Formule :
     *   maxAmount = guarantorAmount × maxRatioOnSalary × 5
     *
     * Exemples :
     *   Salaire garant 3 000 DT, ratio 0.40 → 3 000 × 0.40 × 5 = 6 000 DT
     *   Terrain 50 000 DT,        ratio 0.40 → 50 000 × 0.40 × 5 = 100 000 DT
     *   Voiture 20 000 DT,        ratio 0.30 → 20 000 × 0.30 × 5 = 30 000 DT
     *
     * Paramètre :
     *   guarantorAmount (double) — montant déclaré par le client pour son garant
     *
     * Réponse :
     * {
     *   "maxAmount"             : 6000.0,
     *   "guarantorAmount"       : 3000.0,
     *   "ratio"                 : 0.4,
     *   "multiplier"            : 5.0,
     *   "minGuarantorAmount"    : 1000.0,
     *   "isGuarantorSufficient" : true,
     *   "warning"               : ""
     * }
     */
    @GetMapping("/{id}/preview-amount")
    public ResponseEntity<?> previewAmount(
            @PathVariable Long id,
            @RequestParam(required = false) Double guarantorAmount) {

        CreditPack pack = packRepo.findById(id).orElse(null);
        if (pack == null) return ResponseEntity.notFound().build();

        double minRequired = pack.getMinGuarantorAmount() != null ? pack.getMinGuarantorAmount() : 0.0;
        double ratio       = pack.getMaxRatioOnSalary()   != null ? pack.getMaxRatioOnSalary()   : 0.0;

        // Montant garant non fourni
        if (guarantorAmount == null || guarantorAmount <= 0) {
            return ResponseEntity.ok(Map.of(
                    "maxAmount",             0.0,
                    "guarantorAmount",       0.0,
                    "ratio",                 ratio,
                    "multiplier",            CREDIT_MULTIPLIER,
                    "minGuarantorAmount",    minRequired,
                    "isGuarantorSufficient", false,
                    "warning",               "Veuillez saisir le montant de votre garant."
            ));
        }

        if (ratio <= 0) {
            return ResponseEntity.ok(Map.of(
                    "maxAmount",             0.0,
                    "guarantorAmount",       guarantorAmount,
                    "ratio",                 ratio,
                    "multiplier",            CREDIT_MULTIPLIER,
                    "minGuarantorAmount",    minRequired,
                    "isGuarantorSufficient", false,
                    "warning",               "Le ratio de ce pack n'est pas configuré."
            ));
        }

        // ── Vérification minimum garant ──────────────────────────────────────
        boolean isGuarantorSufficient = (minRequired <= 0) || (guarantorAmount >= minRequired);

        // ── Calcul : guarantorAmount × ratio × 5 ────────────────────────────
        double maxAmount = guarantorAmount * ratio * CREDIT_MULTIPLIER;

        String warning = "";
        if (!isGuarantorSufficient) {
            warning = String.format(
                    "Le montant du garant est insuffisant. " +
                            "Minimum requis pour ce pack : %.0f DT (déclaré : %.0f DT).",
                    minRequired, guarantorAmount
            );
        }

        return ResponseEntity.ok(Map.of(
                "maxAmount",             maxAmount,
                "guarantorAmount",       guarantorAmount,
                "ratio",                 ratio,
                "multiplier",            CREDIT_MULTIPLIER,
                "minGuarantorAmount",    minRequired,
                "isGuarantorSufficient", isGuarantorSufficient,
                "warning",               warning
        ));
    }

    // ─── CREATE ──────────────────────────────────────────────────────────────
    @PostMapping
    public ResponseEntity<CreditPack> create(@RequestBody CreditPackCreationDTO dto) {
        if (dto.getName() == null || dto.getName().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(null);
        }

        CreditPack pack = new CreditPack();
        pack.setName(dto.getName().trim());
        pack.setSector(dto.getSector());
        pack.setDescription(dto.getDescription());
        pack.setMaxRatioOnSalary(dto.getMaxRatioOnSalary());
        pack.setMinGuarantorAmount(dto.getMinGuarantorAmount());
        CreditPack saved = packRepo.save(pack);

        saveFieldsAndDocs(saved, dto);
        return ResponseEntity.status(201).body(saved);
    }

    // ─── UPDATE ──────────────────────────────────────────────────────────────
    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<CreditPack> update(@PathVariable Long id, @RequestBody CreditPackCreationDTO dto) {
        return packRepo.findById(id).map(existing -> {
            existing.setName(dto.getName());
            existing.setSector(dto.getSector());
            existing.setDescription(dto.getDescription());
            existing.setMaxRatioOnSalary(dto.getMaxRatioOnSalary());
            existing.setMinGuarantorAmount(dto.getMinGuarantorAmount());
            CreditPack updated = packRepo.save(existing);
            fieldRepo.deleteByPackId(id);
            docRepo.deleteByPackId(id);
            saveFieldsAndDocs(updated, dto);
            return ResponseEntity.ok(updated);
        }).orElse(ResponseEntity.notFound().build());
    }

    // ─── DELETE ──────────────────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!packRepo.existsById(id)) return ResponseEntity.notFound().build();

        List<Long> projectIds = projectRepo.findProjectIdsByPackId(id);
        for (Long pid : projectIds) {
            revenueRepo.deleteByProjectId(pid);
            documentRepo.deleteByProjectId(pid);
        }
        projectRepo.deleteByPackId(id);
        fieldRepo.deleteByPackId(id);
        docRepo.deleteByPackId(id);
        packRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // ─── HELPER ──────────────────────────────────────────────────────────────
    private void saveFieldsAndDocs(CreditPack pack, CreditPackCreationDTO dto) {
        if (dto.getFields() != null) {
            dto.getFields().forEach(name -> {
                PackFieldDefinition field = new PackFieldDefinition();
                field.setFieldKey(name.toLowerCase().replaceAll("\\s+", "_"));
                field.setLabel(name);
                field.setFieldType("TEXT");
                field.setRequired(true);
                field.setCreditPack(pack);
                fieldRepo.save(field);
            });
        }
        if (dto.getRequiredDocuments() != null) {
            dto.getRequiredDocuments().forEach(type -> {
                PackRequiredDocument doc = new PackRequiredDocument();
                doc.setDocumentType(DocumentType.valueOf(type));
                doc.setCreditPack(pack);
                docRepo.save(doc);
            });
        }
    }
}