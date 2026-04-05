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
 * ── Deux formules de calcul du montant maximum ─────────────────────────────
 *
 *  guarantorType = "SALARY"  (garant = salaire mensuel)
 *    maxAmount = salaireMensuel × pack.maxRatioOnSalary × 5
 *    Exemple : 3 000 DT × 0.40 × 5 = 6 000 DT
 *
 *  guarantorType = "ASSET"   (garant = bien : maison, terrain, voiture…)
 *    maxAmount = valeurBien × 80%
 *    Le ratio du pack et le coefficient × 5 ne s'appliquent PAS.
 *    Exemple : maison 100 000 DT → 80 000 DT accordables
 *              voiture 20 000 DT → 16 000 DT accordables
 *
 * ── Paramètre supplémentaire dans preview-amount ──────────────────────────
 *  guarantorType : "SALARY" (défaut) | "ASSET"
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

    /** Coefficient pour garant salaire : salaire × ratio × SALARY_MULTIPLIER */
    private static final double SALARY_MULTIPLIER = 5.0;
    /** Taux pour garant bien immobilier / actif : valeur × ASSET_RATE */
    private static final double ASSET_RATE        = 0.80;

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
     * Calcule le montant maximum accordable selon le type de garant.
     *
     * Paramètres :
     *   guarantorAmount (double) — valeur du garant en DT
     *   guarantorType   (String) — "SALARY" ou "ASSET" (défaut : "SALARY")
     *
     * Réponse :
     * {
     *   "maxAmount"             : 6000.0,
     *   "guarantorAmount"       : 3000.0,
     *   "guarantorType"         : "SALARY",
     *   "formula"               : "3000 × 40% × 5",   // lisible pour le frontend
     *   "minGuarantorAmount"    : 1000.0,
     *   "isGuarantorSufficient" : true,
     *   "warning"               : ""
     * }
     */
    @GetMapping("/{id}/preview-amount")
    public ResponseEntity<?> previewAmount(
            @PathVariable Long id,
            @RequestParam(required = false)                     Double guarantorAmount,
            @RequestParam(required = false, defaultValue = "SALARY") String guarantorType) {

        CreditPack pack = packRepo.findById(id).orElse(null);
        if (pack == null) return ResponseEntity.notFound().build();

        double minRequired = pack.getMinGuarantorAmount() != null ? pack.getMinGuarantorAmount() : 0.0;
        double ratio       = pack.getMaxRatioOnSalary()   != null ? pack.getMaxRatioOnSalary()   : 0.0;
        boolean isSalary   = !"ASSET".equalsIgnoreCase(guarantorType);

        // Montant garant non fourni
        if (guarantorAmount == null || guarantorAmount <= 0) {
            return ResponseEntity.ok(Map.of(
                    "maxAmount",             0.0,
                    "guarantorAmount",       0.0,
                    "guarantorType",         isSalary ? "SALARY" : "ASSET",
                    "formula",               "",
                    "minGuarantorAmount",    minRequired,
                    "isGuarantorSufficient", false,
                    "warning",               isSalary
                            ? "Veuillez saisir le salaire mensuel du garant."
                            : "Veuillez saisir la valeur du bien donné en garantie."
            ));
        }

        // ── Vérification minimum garant ──────────────────────────────────────
        boolean isGuarantorSufficient = (minRequired <= 0) || (guarantorAmount >= minRequired);

        // ── Calcul selon le type de garant ───────────────────────────────────
        double maxAmount;
        String formula;

        if (isSalary) {
            // SALARY : salaire × ratio × 5
            if (ratio <= 0) {
                return ResponseEntity.ok(Map.of(
                        "maxAmount",             0.0,
                        "guarantorAmount",       guarantorAmount,
                        "guarantorType",         "SALARY",
                        "formula",               "",
                        "minGuarantorAmount",    minRequired,
                        "isGuarantorSufficient", false,
                        "warning",               "Le ratio de ce pack n'est pas configuré."
                ));
            }
            maxAmount = guarantorAmount * ratio * SALARY_MULTIPLIER;
            formula   = String.format("%.0f DT × %.0f%% × %.0f",
                    guarantorAmount, ratio * 100, SALARY_MULTIPLIER);
        } else {
            // ASSET : valeurBien × 80%
            maxAmount = guarantorAmount * ASSET_RATE;
            formula   = String.format("%.0f DT × 80%%", guarantorAmount);
        }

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
                "guarantorType",         isSalary ? "SALARY" : "ASSET",
                "formula",               formula,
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