package tn.esprit.backendmawalni.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.entities.Document;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
import tn.esprit.backendmawalni.repositories.DocumentRepository;
import tn.esprit.backendmawalni.services.DocumentService;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping("/upload")
    public ResponseEntity<Document> uploadDocument(
            @RequestParam("projectId") Long projectId,
            @RequestParam("documentType") String documentTypeStr,
            @RequestPart("file") MultipartFile file) {

        try {
            DocumentType documentType = DocumentType.valueOf(documentTypeStr);
            Document document = documentService.upload(projectId, documentType, file);
            return ResponseEntity.ok(document);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(null);
        }
    }

    @GetMapping("/project/{projectId}")
    public List<Document> getDocumentsByProject(@PathVariable Long projectId) {
        return documentService.getByProject(projectId);
    }

    @PutMapping("/{id}/verify")
    public Document verifyDocument(
            @PathVariable Long id,
            @RequestParam Boolean verified,
            @RequestParam(required = false) String comment) {
        return documentService.verify(id, verified, comment);
    }
    @GetMapping("/all")
    public List<Document> getAllDocuments() {
        return documentService.getAllDocuments();
    }
}