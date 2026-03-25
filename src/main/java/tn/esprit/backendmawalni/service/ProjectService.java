package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.ProjectResponseDTO;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.entities.Document;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
import tn.esprit.backendmawalni.entities.enums.ProjectStatus;
import tn.esprit.backendmawalni.repository.CreditPackRepository;
import tn.esprit.backendmawalni.repository.DocumentRepository;
import tn.esprit.backendmawalni.repository.ProjectRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final CreditPackRepository creditPackRepository;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;

    // ==================== CREATION ====================
    public Project createProject(Long packId, Map<String, Object> dynamicFields,
                                 List<MultipartFile> documents, Long userId) {
        CreditPack pack = creditPackRepository.findById(packId)
                .orElseThrow(() -> new RuntimeException("Pack not found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Project project = new Project();
        project.setProjectName(pack.getName() + " Request");
        project.setStatus(ProjectStatus.DRAFT.name());
        project.setCreatedAt(LocalDateTime.now());
        project.setUpdatedAt(LocalDateTime.now());
        project.setDynamicFields(dynamicFields.toString());
        project.setCreditPack(pack);
        project.setUser(user);

        project = projectRepository.save(project);

        saveDocuments(documents, pack, project);

        return project;
    }

    // ==================== MISE À JOUR ====================
    public Project updateProject(Long id, Map<String, Object> dynamicFields,
                                 List<MultipartFile> documents, Long userId) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        if (!project.getUser().getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        ProjectStatus status = ProjectStatus.valueOf(project.getStatus());
        if (status == ProjectStatus.ACCEPTED || status == ProjectStatus.REJECTED) {
            throw new RuntimeException("Cannot modify accepted or rejected project");
        }

        project.setDynamicFields(dynamicFields.toString());
        project.setUpdatedAt(LocalDateTime.now());

        if (documents != null && !documents.isEmpty()) {
            // supprimer anciens documents
            List<Document> oldDocs = documentRepository.findByProject_ProjectId(project.getProjectId());
            documentRepository.deleteAll(oldDocs);

            saveDocuments(documents, project.getCreditPack(), project);
        }

        return projectRepository.save(project);
    }

    // ==================== DOCUMENTS ====================
    private void saveDocuments(List<MultipartFile> documents, CreditPack pack, Project project) {
        if (documents == null || documents.isEmpty()) return;

        List<String> requiredDocs = pack.getDocuments().stream()
                .map(d -> d.getDocumentType().name())
                .toList();

        if (documents.size() != requiredDocs.size()) {
            throw new RuntimeException("Nombre de documents incorrect");
        }

        for (int i = 0; i < documents.size(); i++) {
            MultipartFile file = documents.get(i);
            DocumentType type = DocumentType.valueOf(requiredDocs.get(i));
            saveDocument(file, project, type);
        }
    }

    private void saveDocument(MultipartFile file, Project project, DocumentType type) {
        try {
            String uploadDir = "uploads/";
            Files.createDirectories(Path.of(uploadDir));

            String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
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

    // ==================== DTO ====================
    private ProjectResponseDTO toDTO(Project project) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.setProjectId(project.getProjectId());
        dto.setProjectName(project.getProjectName());
        dto.setStatus(project.getStatus());
        dto.setCalculatedMaxAmount(project.getCalculatedMaxAmount());
        dto.setRequestDate(project.getRequestDate());
        dto.setDecisionDate(project.getDecisionDate());
        dto.setClientConfirmation(project.getClientConfirmation());
        dto.setAdminComment(project.getAdminComment());
        dto.setCreatedAt(project.getCreatedAt());
        dto.setUpdatedAt(project.getUpdatedAt());
        dto.setDynamicFields(project.getDynamicFields());

        // ✅ FIX : on envoie un objet CreditPackDTO complet, pas juste l'ID
        if (project.getCreditPack() != null) {
            ProjectResponseDTO.CreditPackDTO packDTO = new ProjectResponseDTO.CreditPackDTO();
            packDTO.setPackId(project.getCreditPack().getPackId());
            packDTO.setName(project.getCreditPack().getName());
            dto.setCreditPack(packDTO);
        }

        return dto;
    }

    public List<ProjectResponseDTO> getProjectsByUserDTO(Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) return List.of(); // utilisateur non trouvé

        List<Project> projects = projectRepository.findByUser_UserId(userId);
        return projects.stream().map(this::toDTO).toList();
    }

    public ProjectResponseDTO getProjectByIdDTO(Long id, Long userId) {
        Project project = getProjectById(id, userId);
        if (project == null) return null;
        return toDTO(project);
    }

    // ==================== RECUP / SUPPRESSION ====================
    public Project getProjectById(Long id, Long userId) {
        Optional<Project> projectOpt = projectRepository.findById(id);
        if (projectOpt.isEmpty()) return null;

        Project project = projectOpt.get();
        if (!project.getUser().getUserId().equals(userId)) return null;

        return project;
    }

    public List<Document> getDocumentsByProject(Long projectId) {
        return documentRepository.findByProject_ProjectId(projectId);
    }

    public void deleteProject(Long id, Long userId) {
        Project project = getProjectById(id, userId);
        if (project == null) throw new RuntimeException("Project not found");

        ProjectStatus status = ProjectStatus.valueOf(project.getStatus());
        if (status == ProjectStatus.ACCEPTED || status == ProjectStatus.REJECTED) {
            throw new RuntimeException("Impossible de supprimer une demande acceptée ou rejetée");
        }

        List<Document> docs = documentRepository.findByProject_ProjectId(id);
        documentRepository.deleteAll(docs);

        projectRepository.deleteById(id);
    }
}