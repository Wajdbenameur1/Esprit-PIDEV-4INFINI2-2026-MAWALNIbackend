package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CreditPackCreationDTO;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.entities.PackFieldDefinition;
import tn.esprit.backendmawalni.entities.PackRequiredDocument;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
import tn.esprit.backendmawalni.repositories.CreditPackRepository;
import tn.esprit.backendmawalni.repositories.PackFieldDefinitionRepository;
import tn.esprit.backendmawalni.repositories.PackRequiredDocumentRepository;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/credit-packs")
@RequiredArgsConstructor
public class CreditPackController {

    private final CreditPackRepository packRepo;
    private final PackFieldDefinitionRepository fieldRepo;
    private final PackRequiredDocumentRepository docRepo;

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

        // Création des champs (fields) à partir de List<String>
        if (dto.getFields() != null && !dto.getFields().isEmpty()) {
            List<PackFieldDefinition> fields = dto.getFields().stream()
                    .map(name -> {
                        PackFieldDefinition field = new PackFieldDefinition();
                        field.setFieldKey(name.toLowerCase().replaceAll("\\s+", "_"));
                        field.setLabel(name);
                        field.setFieldType("TEXT");
                        field.setRequired(true);
                        field.setCreditPack(savedPack);
                        return field;
                    })
                    .map(fieldRepo::save)  // Sauvegarde chaque field
                    .collect(Collectors.toList());
        }

        // Création des documents requis à partir de List<String>
        if (dto.getRequiredDocuments() != null && !dto.getRequiredDocuments().isEmpty()) {
            List<PackRequiredDocument> docs = dto.getRequiredDocuments().stream()
                    .map(type -> {
                        PackRequiredDocument doc = new PackRequiredDocument();
                        doc.setDocumentType(DocumentType.valueOf(type));
                        doc.setCreditPack(savedPack);
                        return doc;
                    })
                    .map(docRepo::save)  // Sauvegarde chaque doc
                    .collect(Collectors.toList());
        }

        // Retourne le pack créé (avec ID généré)
        return ResponseEntity.status(201).body(savedPack);
    }
}