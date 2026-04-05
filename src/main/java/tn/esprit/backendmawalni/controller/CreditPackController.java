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
 *  • CREATE / UPDATE : persiste minGuarantorAmount.
 *  • GET /{id}/preview-amount : nouvelle formule basée sur le montant garant
 *    envoyé par le client (paramètre guarantorAmount).
 *    Formule : maxAmount = guarantorAmount × pack.maxRatioOnSalary
 *    Le preview vérifie aussi si guarantorAmount ≥ pack.minGuarantorAmount.
 *  • L'authentification (@AuthenticationPrincipal) est retirée du preview
 *    car le calcul dépend du garant saisit, pas du profil utilisateur.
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

    // ─── PREVIEW MONTANT MAX ──────────────────────────────────────────────────
    /**
     * Calcule en temps réel le montant maximum accordable selon le garant.
     *
     * Nouvelle formule :
     *   maxAmount = guarantorAmount × pack.maxRatioOnSalary
     *
     * Le frontend appelle cet endpoint dès que le client saisit son montant garant
     * et dès qu'il change de pack, AVANT toute soumission.
     *
     * Paramètre :
     *   guarantorAmount (double) — montant déclaré pour le garant (DT)
     *
     * Réponse :
     *   {
     *     "maxAmount"           : 8000.0,
     *     "guarantorAmount"     : 20000.0,
     *     "ratio"               : 0.4,
     *     "minGuarantorAmount"  : 5000.0,
     *     "isGuarantorSufficient": true,
     *     "warning"             : ""
     *   }
     */
    @GetMapping("/{id}/preview-amount")
    public ResponseEntity<?> previewAmount(
            @PathVariable Long id,
            @RequestParam(required = false) Double guarantorAmount) {

        CreditPack pack = packRepo.findById(id).orElse(null);
        if (pack == null) {
            return ResponseEntity.notFound().build();
        }

        // Montant garant non fourni
        if (guarantorAmount == null || guarantorAmount <= 0) {
            return ResponseEntity.ok(Map.of(
                    "maxAmount",            0.0,
                    "guarantorAmount",      0.0,
                    "ratio",                pack.getMaxRatioOnSalary() != null ? pack.getMaxRatioOnSalary() : 0.0,
                    "minGuarantorAmount",   pack.getMinGuarantorAmount() != null ? pack.getMinGuarantorAmount() : 0.0,
                    "isGuarantorSufficient", false,
                    "warning",              "Veuillez saisir le montant de votre garant."
            ));
        }

        if (pack.getMaxRatioOnSalary() == null) {
            return ResponseEntity.ok(Map.of(
                    "maxAmount",            0.0,
                    "guarantorAmount",      guarantorAmount,
                    "ratio",                0.0,
                    "minGuarantorAmount",   pack.getMinGuarantorAmount() != null ? pack.getMinGuarantorAmount() : 0.0,
                    "isGuarantorSufficient", false,
                    "warning",              "Le ratio de ce pack n'est pas configuré."
            ));
        }

        // ── Vérification montant minimum garant ──────────────────────────────
        double minRequired = pack.getMinGuarantorAmount() != null ? pack.getMinGuarantorAmount() : 0.0;
        boolean isGuarantorSufficient = guarantorAmount >= minRequired;

        // ── Calcul montant maximum ────────────────────────────────────────────
        // Formule : maxAmount = guarantorAmount × maxRatioOnSalary
        double maxAmount = guarantorAmount * pack.getMaxRatioOnSalary();

        String warning = "";
        if (!isGuarantorSufficient && minRequired > 0) {
            warning = String.format(
                    "Le montant du garant est insuffisant. Minimum requis : %.0f DT (votre garant : %.0f DT).",
                    minRequired, guarantorAmount
            );
        }

        return ResponseEntity.ok(Map.of(
                "maxAmount",             maxAmount,
                "guarantorAmount",       guarantorAmount,
                "ratio",                 pack.getMaxRatioOnSalary(),
                "minGuarantorAmount",    minRequired,
                "isGuarantorSufficient", isGuarantorSufficient,
                "warning",               warning
        ));
    }

    // ─── CHECK IF NAME EXISTS ─────────────────────────────────────────────────
    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> existsByName(@PathVariable String name) {
        boolean exists = packRepo.existsByName(name.trim());
        return ResponseEntity.ok(exists);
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
        // ★ NOUVEAU
        pack.setMinGuarantorAmount(dto.getMinGuarantorAmount());

        CreditPack savedPack = packRepo.save(pack);

        saveFieldsAndDocs(savedPack, dto);

        return ResponseEntity.status(201).body(savedPack);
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
            // ★ NOUVEAU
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