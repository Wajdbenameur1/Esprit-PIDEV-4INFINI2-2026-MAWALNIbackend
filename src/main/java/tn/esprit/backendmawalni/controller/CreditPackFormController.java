package tn.esprit.backendmawalni.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.PackFormResponseDTO;
import tn.esprit.backendmawalni.entities.PackFieldDefinition;
import tn.esprit.backendmawalni.entities.PackRequiredDocument;
import tn.esprit.backendmawalni.repositories.CreditPackRepository;
import tn.esprit.backendmawalni.repositories.PackFieldDefinitionRepository;
import tn.esprit.backendmawalni.repositories.PackRequiredDocumentRepository;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/credit-packs")
public class CreditPackFormController {

    private final PackFieldDefinitionRepository fieldRepo;
    private final PackRequiredDocumentRepository docRepo;
    private final CreditPackRepository packRepo;

    public CreditPackFormController(
            PackFieldDefinitionRepository fieldRepo,
            PackRequiredDocumentRepository docRepo,
            CreditPackRepository packRepo) {
        this.fieldRepo = fieldRepo;
        this.docRepo = docRepo;
        this.packRepo = packRepo;
    }

    @GetMapping("/{id}/form")
    public ResponseEntity<PackFormResponseDTO> getPackForm(@PathVariable Long id) {
        if (!packRepo.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        List<PackFieldDefinition> fields = fieldRepo.findByCreditPack_PackId(id);
        List<PackRequiredDocument> documents = docRepo.findByCreditPack_PackId(id);

        PackFormResponseDTO dto = new PackFormResponseDTO();

        dto.setFields(fields.stream().map(f -> {
            PackFormResponseDTO.FieldDTO fd = new PackFormResponseDTO.FieldDTO();
            fd.setFieldKey(f.getFieldKey());
            fd.setLabel(f.getLabel());
            fd.setFieldType(f.getFieldType());
            fd.setRequired(f.getRequired());
            return fd;
        }).collect(Collectors.toList()));

        dto.setDocuments(documents.stream()
                .map(d -> d.getDocumentType().name())
                .collect(Collectors.toList()));

        return ResponseEntity.ok(dto);
    }
}