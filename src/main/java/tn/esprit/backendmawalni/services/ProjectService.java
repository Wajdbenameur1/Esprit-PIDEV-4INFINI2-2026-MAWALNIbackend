package tn.esprit.backendmawalni.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.entities.Document;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
import tn.esprit.backendmawalni.entities.enums.ProjectStatus;
import tn.esprit.backendmawalni.repositories.CreditPackRepository;
import tn.esprit.backendmawalni.repositories.ProjectRepository;
import tn.esprit.backendmawalni.Repository.UserRepository; // Ajout pour userRepo
import tn.esprit.backendmawalni.repositories.DocumentRepository; // Ajout pour documentRepo

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final CreditPackRepository creditPackRepository;
    private final UserRepository userRepository; // ← AJOUTÉ
    private final DocumentRepository documentRepository; // ← AJOUTÉ

    public Project createProject(Long packId, Map<String, Object> dynamicFields, List<MultipartFile> documents, Long userId) {
        CreditPack pack = creditPackRepository.findById(packId).orElseThrow(() -> new RuntimeException("Pack not found"));

        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

        Project project = new Project();
        project.setProjectName(pack.getName() + " Request");
        project.setStatus(ProjectStatus.DRAFT.toString());
        project.setCreatedAt(LocalDateTime.now());
        project.setUpdatedAt(LocalDateTime.now());
        project.setDynamicFields(dynamicFields.toString());
        project.setCreditPack(pack);
        project.setUser(user);

        project = projectRepository.save(project);

        // Handle documents
        if (documents != null && !documents.isEmpty()) {
            List<String> requiredDocs = pack.getDocuments().stream().map(d -> d.getDocumentType().name()).toList();
            if (documents.size() != requiredDocs.size()) {
                throw new RuntimeException("Nombre de documents incorrect");
            }

            for (int i = 0; i < documents.size(); i++) {
                MultipartFile file = documents.get(i);
                DocumentType type = DocumentType.valueOf(requiredDocs.get(i));
                saveDocument(file, project, type);
            }
        }

        return project;
    }

    public Project updateProject(Long id, Map<String, Object> dynamicFields, List<MultipartFile> documents, Long userId) {
        Project project = projectRepository.findById(id).orElseThrow(() -> new RuntimeException("Project not found"));

        if (!project.getUser().getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        ProjectStatus status = ProjectStatus.valueOf(project.getStatus());
        if (status == ProjectStatus.ACCEPTED || status == ProjectStatus.REJECTED) {
            throw new RuntimeException("Cannot modify accepted or rejected project");
        }

        project.setDynamicFields(dynamicFields.toString());
        project.setUpdatedAt(LocalDateTime.now());

        // Handle new documents (replace or add)
        if (documents != null && !documents.isEmpty()) {
            // Supprimer anciens documents si besoin
            List<Document> oldDocs = documentRepository.findByProject_ProjectId(project.getProjectId());
            documentRepository.deleteAll(oldDocs);

            List<String> requiredDocs = project.getCreditPack().getDocuments().stream().map(d -> d.getDocumentType().name()).toList();
            for (int i = 0; i < documents.size(); i++) {
                MultipartFile file = documents.get(i);
                DocumentType type = DocumentType.valueOf(requiredDocs.get(i));
                saveDocument(file, project, type);
            }
        }

        return projectRepository.save(project);
    }

    private void saveDocument(MultipartFile file, Project project, DocumentType type) {
        try {
            String uploadDir = "uploads/";
            Files.createDirectories(Path.of(uploadDir));

            String fileName = file.getOriginalFilename();
            Path filePath = Path.of(uploadDir + fileName);
            Files.write(filePath, file.getBytes());

            Document doc = new Document();
            doc.setDocumentType(type);
            doc.setFilePath(filePath.toString());
            doc.setUploadDate(LocalDate.now());
            doc.setVerified(false);
            doc.setProject(project);
            doc.setUser(project.getUser());

            documentRepository.save(doc);
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du document", e);
        }
    }

    public List<Project> getProjectsByUser(Long userId) {
        return projectRepository.findByUser_UserId(userId);
    }

    public Project getProjectById(Long id, Long userId) {
        Project project = projectRepository.findById(id).orElse(null);
        if (project != null && project.getUser().getUserId().equals(userId)) {
            return project;
        }
        return null;
    }

    public List<Document> getDocumentsByProject(Long projectId) {
        return documentRepository.findByProject_ProjectId(projectId);
    }
}