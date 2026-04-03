package tn.esprit.backendmawalni.controller;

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
    // ─── CHECK IF NAME EXISTS ───
    @GetMapping("/exists/{name}")
    public ResponseEntity<Boolean> existsByName(@PathVariable String name) {
        boolean exists = packRepo.existsByName(name.trim());
        return ResponseEntity.ok(exists);
    }
}