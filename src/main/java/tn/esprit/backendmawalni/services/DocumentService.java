package tn.esprit.backendmawalni.services;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.entities.Document;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
import tn.esprit.backendmawalni.repositories.DocumentRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;

    public DocumentService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    public Document upload(Long projectId, DocumentType documentType, MultipartFile file) throws IOException {
        // Créer dossier uploads si absent
        String uploadDir = "uploads/";
        Files.createDirectories(Path.of(uploadDir));

        String fileName = file.getOriginalFilename();
        Path filePath = Path.of(uploadDir + fileName);
        Files.write(filePath, file.getBytes());

        Project project = new Project();
        project.setProjectId(projectId); // référence seulement

        User user = new User();
        user.setUserId(1L);// À adapter selon ton contexte (peut être passé en paramètre)
        // user.setUserId(userId); // si tu passes userId

        Document doc = new Document();
        doc.setDocumentType(documentType);
        doc.setFilePath(filePath.toString());
        doc.setUploadDate(LocalDate.now());
        doc.setVerified(false);
        doc.setProject(project);
        doc.setUser(user);

        return documentRepository.save(doc);
    }

    public List<Document> getByProject(Long projectId) {
        return documentRepository.findByProject_ProjectId(projectId);
    }

    public Document verify(Long documentId, Boolean verified, String comment) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found"));

        doc.setVerified(verified);
        doc.setVerificationComment(comment);

        return documentRepository.save(doc);
    }
    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }
}