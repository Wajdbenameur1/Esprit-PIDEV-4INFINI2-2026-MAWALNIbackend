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
import tn.esprit.backendmawalni.service.NotificationService;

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
    // ★ Injection du service de notifications
    private final NotificationService            notificationService;

    private static final double SALARY_MULTIPLIER = 5.0;
    private static final double ASSET_RATE        = 0.80;

    @GetMapping
    public List<CreditPack> getAll() {
        return packRepo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<CreditPack> getById(@PathVariable Long id) {
        return packRepo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> existsByName(@PathVariable String name) {
        return ResponseEntity.ok(packRepo.existsByName(name.trim()));
    }

    @GetMapping("/{id}/preview-amount")
    public ResponseEntity<?> previewAmount(
            @PathVariable Long id,
            @RequestParam(required = false)                          Double guarantorAmount,
            @RequestParam(required = false, defaultValue = "SALARY") String guarantorType) {

        CreditPack pack = packRepo.findById(id).orElse(null);
        if (pack == null) return ResponseEntity.notFound().build();

        double minRequired = pack.getMinGuarantorAmount() != null ? pack.getMinGuarantorAmount() : 0.0;
        double ratio       = pack.getMaxRatioOnSalary()   != null ? pack.getMaxRatioOnSalary()   : 0.0;
        boolean isSalary   = !"ASSET".equalsIgnoreCase(guarantorType);

        if (guarantorAmount == null || guarantorAmount <= 0) {
            return ResponseEntity.ok(Map.of(
                    "maxAmount", 0.0, "guarantorAmount", 0.0,
                    "guarantorType", isSalary ? "SALARY" : "ASSET",
                    "formula", "", "minGuarantorAmount", minRequired,
                    "isGuarantorSufficient", false,
                    "warning", isSalary
                            ? "Veuillez saisir le salaire mensuel du garant."
                            : "Veuillez saisir la valeur du bien donné en garantie."
            ));
        }

        boolean isGuarantorSufficient = (minRequired <= 0) || (guarantorAmount >= minRequired);
        double  maxAmount;
        String  formula;

        if (isSalary) {
            if (ratio <= 0) {
                return ResponseEntity.ok(Map.of(
                        "maxAmount", 0.0, "guarantorAmount", guarantorAmount,
                        "guarantorType", "SALARY", "formula", "",
                        "minGuarantorAmount", minRequired,
                        "isGuarantorSufficient", false,
                        "warning", "Le ratio de ce pack n'est pas configuré."
                ));
            }
            maxAmount = guarantorAmount * ratio * SALARY_MULTIPLIER;
            formula   = String.format("%.0f DT × %.0f%% × %.0f", guarantorAmount, ratio * 100, SALARY_MULTIPLIER);
        } else {
            maxAmount = guarantorAmount * ASSET_RATE;
            formula   = String.format("%.0f DT × 80%%", guarantorAmount);
        }

        String warning = "";
        if (!isGuarantorSufficient) {
            warning = String.format(
                    "Le montant du garant est insuffisant. Minimum requis : %.0f DT (déclaré : %.0f DT).",
                    minRequired, guarantorAmount
            );
        }

        return ResponseEntity.ok(Map.of(
                "maxAmount", maxAmount, "guarantorAmount", guarantorAmount,
                "guarantorType", isSalary ? "SALARY" : "ASSET",
                "formula", formula, "minGuarantorAmount", minRequired,
                "isGuarantorSufficient", isGuarantorSufficient, "warning", warning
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

        // ★ Notifier tous les clients qu'un nouveau pack est disponible
        try {
            notificationService.notifyAllClientsNewPack(
                    saved.getPackId(), saved.getName(), saved.getSector()
            );
        } catch (Exception ignored) { /* ne pas bloquer la création */ }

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

            // ★ Notifier les clients que le pack a été mis à jour
            try {
                notificationService.notifyPackUpdated(updated.getPackId(), updated.getName());
            } catch (Exception ignored) {}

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