package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CreditPackCreationDTO;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.entities.PackFieldDefinition;
import tn.esprit.backendmawalni.entities.PackRequiredDocument;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.repository.*;
import tn.esprit.backendmawalni.service.EmailService;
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
    private final UserRepository                 userRepo;        // ★ pour récupérer tous les clients
    private final NotificationService            notificationService;
    private final EmailService                   emailService;    // ★ pour envoyer les emails clients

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
                            ? "Please enter the guarantor's monthly salary."
                            : "Please enter the value of the asset provided as collateral."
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
                        "warning", "The ratio for this pack is not configured."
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
                    "Guarantor amount is insufficient. Minimum required: %.0f DT (declared: %.0f DT).",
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

        // Notification in-app pour tous les clients
        try {
            notificationService.notifyAllClientsNewPack(
                    saved.getPackId(), saved.getName(), saved.getSector()
            );
        } catch (Exception ignored) {}

        // ★ Email à tous les clients pour les informer du nouveau pack
        try {
            List<User> clients = userRepo.findAllByRole(Role.Clients);            for (User client : clients) {
                if (client.getEmail() != null) {
                    String clientName = client.getName() != null ? client.getName() : client.getEmail();
                    emailService.sendNewPackAvailableEmail(
                            client.getEmail(),
                            clientName,
                            saved.getName(),
                            saved.getSector() != null ? saved.getSector() : "Général",
                            saved.getDescription()
                    );
                }
            }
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

            // Notification in-app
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