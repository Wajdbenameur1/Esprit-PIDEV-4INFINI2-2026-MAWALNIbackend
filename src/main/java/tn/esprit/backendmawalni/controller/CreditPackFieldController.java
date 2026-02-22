package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.entities.PackFieldDefinition;
import tn.esprit.backendmawalni.entities.PackRequiredDocument;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
import tn.esprit.backendmawalni.repositories.CreditPackRepository;
import tn.esprit.backendmawalni.repositories.PackFieldDefinitionRepository;
import tn.esprit.backendmawalni.repositories.PackRequiredDocumentRepository;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CreditPackFieldController {

    private final CreditPackRepository packRepo;
    private final PackFieldDefinitionRepository fieldRepo;
    private final PackRequiredDocumentRepository docRepo;

    @PostMapping("/pack-fields/{packId}")
    public ResponseEntity<?> saveFields(@PathVariable Long packId, @RequestBody List<String> fields) {
        CreditPack pack = packRepo.findById(packId).orElse(null);
        if (pack == null) {
            return ResponseEntity.notFound().build();
        }

        for (String f : fields) {
            PackFieldDefinition field = new PackFieldDefinition();
            field.setFieldKey(f.replaceAll("\\s+", "_").toLowerCase());
            field.setLabel(f);
            field.setFieldType("TEXT");
            field.setRequired(true);
            field.setCreditPack(pack);
            fieldRepo.save(field);
        }

        return ResponseEntity.ok().build();
    }

    @PostMapping("/pack-documents/{packId}")
    public ResponseEntity<?> saveDocuments(@PathVariable Long packId, @RequestBody List<String> docs) {
        CreditPack pack = packRepo.findById(packId).orElse(null);
        if (pack == null) {
            return ResponseEntity.notFound().build();
        }

        for (String d : docs) {
            try {
                PackRequiredDocument doc = new PackRequiredDocument();
                doc.setDocumentType(DocumentType.valueOf(d));
                doc.setCreditPack(pack);
                docRepo.save(doc);
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().body("Type de document invalide : " + d);
            }
        }

        return ResponseEntity.ok().build();
    }

    // Méthode getForm → supprimée ou déplacée dans CreditPackFormController
    // Ne pas la laisser ici pour éviter conflit d'URL
}