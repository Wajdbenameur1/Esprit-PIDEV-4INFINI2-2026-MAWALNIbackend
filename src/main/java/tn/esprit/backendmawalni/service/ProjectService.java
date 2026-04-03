package tn.esprit.backendmawalni.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.ProjectResponseDTO;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.entities.Document;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.DocumentType;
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

    private final ProjectRepository    projectRepository;
    private final CreditPackRepository creditPackRepository;
    private final UserRepository       userRepository;
    private final DocumentRepository   documentRepository;
    private final ObjectMapper         objectMapper;

    // ==================== HELPER JSON ====================
    private String toJson(Map<String, Object> map) {
        try {
            return objectMapper.writeValueAsString(map);
        } catch (Exception e) {
            return map.toString();
        }
    }

    // ==================== CREATION ====================
    public Project createProject(Long packId, Map<String, Object> dynamicFields,
                                 List<MultipartFile> documents, Long userId) {

        CreditPack pack = creditPackRepository.findById(packId)
                .orElseThrow(() -> new RuntimeException("Pack not found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Project project = new Project();
        project.setProjectName(pack.getName() + " Request");
        project.setStatus("PENDING");
        project.setClientConfirmation(false);
        project.setDynamicFields(toJson(dynamicFields));
        project.setCreditPack(pack);
        project.setUser(user);

        // ─── Calcul automatique du montant maximum accordable ───
        // Formule : salaire_user × maxRatioOnSalary_pack × 5
        if (user.getSalary() != null && user.getSalary() > 0
                && pack.getMaxRatioOnSalary() != null) {
            double calculatedMax = user.getSalary() * pack.getMaxRatioOnSalary() * 5;
            project.setCalculatedMaxAmount(calculatedMax);
        } else {
            project.setCalculatedMaxAmount(null);
        }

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

        String status = project.getStatus();
        if (status.equals("APPROVED") || status.equals("REJECTED")) {
            throw new RuntimeException("Cannot modify accepted or rejected project");
        }

        project.setDynamicFields(toJson(dynamicFields));
        project.setUpdatedAt(LocalDateTime.now());

        // ─── Recalcul du montant maximum au cas où le salaire a changé ───
        User user = project.getUser();
        CreditPack pack = project.getCreditPack();
        if (user.getSalary() != null && user.getSalary() > 0
                && pack.getMaxRatioOnSalary() != null) {
            double calculatedMax = user.getSalary() * pack.getMaxRatioOnSalary() * 5;
            project.setCalculatedMaxAmount(calculatedMax);
        } else {
            project.setCalculatedMaxAmount(null);
        }

        if (documents != null && !documents.isEmpty()) {
            List<Document> oldDocs = documentRepository.findByProject_ProjectId(project.getProjectId());
            documentRepository.deleteAll(oldDocs);
            saveDocuments(documents, pack, project);
        }

        return projectRepository.save(project);
    }

    // ==================== DECISION ADMIN ====================
    public void applyDecision(Long projectId, String status, String adminComment, Long adminId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Projet introuvable"));

        String currentStatus = project.getStatus();
        if (!currentStatus.equals("DRAFT") && !currentStatus.equals("PENDING")) {
            throw new RuntimeException("Ce projet a déjà été traité (" + currentStatus + ")");
        }

        if (!status.equals("APPROVED") && !status.equals("REJECTED")) {
            throw new RuntimeException("Statut invalide : " + status);
        }

        project.setStatus(status);
        project.setAdminComment(adminComment != null ? adminComment.trim() : null);
        project.setDecisionDate(LocalDateTime.now());

        projectRepository.save(project);
    }

    // ==================== GET ALL (admin) ====================
    public List<ProjectResponseDTO> getAllProjectsDTO() {
        return projectRepository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // ==================== GET BY USER ====================
    public List<ProjectResponseDTO> getProjectsByUserDTO(Long userId) {
        if (userRepository.findById(userId).isEmpty()) return List.of();
        return projectRepository.findByUser_UserId(userId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public ProjectResponseDTO getProjectByIdDTO(Long id, Long userId) {
        Project project = getProjectById(id, userId);
        return project == null ? null : toDTO(project);
    }

    // ==================== GET BY ID (ADMIN — sans vérification ownership) ====================
    public ProjectResponseDTO getProjectByIdAdmin(Long id) {
        return projectRepository.findById(id)
                .map(this::toDTO)
                .orElse(null);
    }

    // ==================== RECUP / SUPPRESSION ====================
    public Project getProjectById(Long id, Long userId) {
        Optional<Project> opt = projectRepository.findById(id);
        if (opt.isEmpty()) return null;
        Project project = opt.get();
        if (!project.getUser().getUserId().equals(userId)) return null;
        return project;
    }

    public List<Document> getDocumentsByProject(Long projectId) {
        return documentRepository.findByProject_ProjectId(projectId);
    }

    public void deleteProject(Long id, Long userId) {
        Project project = getProjectById(id, userId);
        if (project == null) throw new RuntimeException("Project not found");

        String status = project.getStatus();
        if (status.equals("APPROVED") || status.equals("REJECTED")) {
            throw new RuntimeException("Impossible de supprimer une demande acceptée ou rejetée");
        }

        documentRepository.deleteAll(documentRepository.findByProject_ProjectId(id));
        projectRepository.deleteById(id);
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
            saveDocument(documents.get(i), project, DocumentType.valueOf(requiredDocs.get(i)));
        }
    }

    private void saveDocument(MultipartFile file, Project project, DocumentType type) {
        try {
            String uploadDir = "uploads/";
            Files.createDirectories(Path.of(uploadDir));
            String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
            Path filePath   = Path.of(uploadDir + fileName);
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

        if (project.getCreditPack() != null) {
            ProjectResponseDTO.CreditPackDTO packDTO = new ProjectResponseDTO.CreditPackDTO();
            packDTO.setPackId(project.getCreditPack().getPackId());
            packDTO.setName(project.getCreditPack().getName());
            packDTO.setSector(project.getCreditPack().getSector());
            packDTO.setMaxRatioOnSalary(project.getCreditPack().getMaxRatioOnSalary());
            dto.setCreditPack(packDTO);
        }

        return dto;
    }
    // ══════════════════════════════════════════════════════════════════════════
// SNIPPET À AJOUTER dans ProjectService.java
// ══════════════════════════════════════════════════════════════════════════
//
// Dans les imports, vérifiez que ProjectRepository expose la méthode
// findByUserIdAndCreditPack_PackId (ou ajoutez-la).
//
// Ajoutez cette méthode dans la classe ProjectService :

    /**
     * Vérifie si l'utilisateur a déjà une demande active (non rejetée) pour un pack donné.
     *
     * Logique :
     *  - REJECTED / REFUSED / REFUSE / REJETE  → demande refusée  → autorisé à re-soumettre
     *  - Tout autre statut                     → demande active    → bloqué
     *
     * @param userId  ID de l'utilisateur
     * @param packId  ID du pack de crédit
     * @return true si une demande active existe déjà
     */
    public boolean hasActiveRequestForPack(Long userId, Long packId) {
        // Statuts considérés comme « rejetés » → le client peut re-soumettre
        List<String> rejectedStatuses = List.of(
                "REJECTED", "REFUSED", "REFUSE", "REJETE"
        );

        List<Project> existing = projectRepository
                .findByUser_UserIdAndCreditPack_PackId(userId, packId);

        // S'il existe au moins un projet dont le statut N'EST PAS rejeté → doublon
        return existing.stream()
                .anyMatch(p -> !rejectedStatuses.contains(
                        (p.getStatus() == null ? "" : p.getStatus().toUpperCase())
                ));
    }

// ══════════════════════════════════════════════════════════════════════════
// MÉTHODE À AJOUTER dans ProjectRepository.java (interface JPA)
// ══════════════════════════════════════════════════════════════════════════

// List<Project> findByUser_UserIdAndCreditPack_PackId(Long userId, Long packId);

}