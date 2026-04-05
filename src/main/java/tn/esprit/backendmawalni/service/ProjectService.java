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
import tn.esprit.backendmawalni.repository.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service de gestion des demandes de crédit (Project).
 *
 * ── Changements ────────────────────────────────────────────────────────────
 *  • Nouvelle formule :
 *      maxAmount = guarantorAmount × pack.maxRatioOnSalary × 5
 *
 *  • Le justificatif garant n'est plus un document à part (index 999).
 *    L'admin a sélectionné des types incluant les docs garant
 *    (GUARANT_SALARY_SLIP, PROPERTY_TITLE…). Le client les upload comme
 *    n'importe quel autre document du pack, dans l'ordre.
 *    → saveDocuments() n'attend plus qu'un doc garant supplémentaire.
 *    → Nombre de fichiers attendus = pack.documents.size() exactement.
 * ───────────────────────────────────────────────────────────────────────────
 */
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository    projectRepository;
    private final CreditPackRepository creditPackRepository;
    private final UserRepository       userRepository;
    private final DocumentRepository   documentRepository;
    private final ObjectMapper         objectMapper;

    /** Même multiplicateur que dans CreditPackController. */
    private static final double CREDIT_MULTIPLIER = 5.0;

    // ==================== HELPER JSON ====================
    private String toJson(Map<String, Object> map) {
        try { return objectMapper.writeValueAsString(map); }
        catch (Exception e) { return map.toString(); }
    }

    // ==================== CRÉATION ====================
    public Project createProject(Long packId, Map<String, Object> dynamicFields,
                                 List<MultipartFile> documents, Long userId) {

        CreditPack pack = creditPackRepository.findById(packId)
                .orElseThrow(() -> new RuntimeException("Pack not found"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Double guarantorAmount = extractGuarantorAmount(dynamicFields);

        // ── Vérification minimum garant ──────────────────────────────────────
        if (pack.getMinGuarantorAmount() != null && pack.getMinGuarantorAmount() > 0) {
            if (guarantorAmount == null || guarantorAmount < pack.getMinGuarantorAmount()) {
                throw new RuntimeException(String.format(
                        "Le montant du garant est insuffisant. " +
                                "Ce pack exige un garant d'au moins %.0f DT (déclaré : %.0f DT).",
                        pack.getMinGuarantorAmount(),
                        guarantorAmount != null ? guarantorAmount : 0.0
                ));
            }
        }

        // ── Calcul maxAmount : guarantorAmount × ratio × 5 ──────────────────
        Double maxAmount = null;
        if (guarantorAmount != null && guarantorAmount > 0 && pack.getMaxRatioOnSalary() != null) {
            maxAmount = guarantorAmount * pack.getMaxRatioOnSalary() * CREDIT_MULTIPLIER;
        }

        Project project = new Project();
        project.setProjectName(pack.getName() + " Request");
        project.setStatus("PENDING");
        project.setClientConfirmation(false);
        project.setDynamicFields(toJson(dynamicFields));
        project.setCreditPack(pack);
        project.setUser(user);
        project.setGuarantorAmount(guarantorAmount);
        project.setMaxAmount(maxAmount);
      // compatibilité

        project = projectRepository.save(project);

        // ── Documents : tous dans l'ordre, y compris docs garant ────────────
        saveDocuments(documents, pack, project);
        return project;
    }

    // ==================== MISE À JOUR ====================
    public Project updateProject(Long id, Map<String, Object> dynamicFields,
                                 List<MultipartFile> documents, Long userId) {

        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        if (!project.getUser().getUserId().equals(userId))
            throw new RuntimeException("Access denied");

        String status = project.getStatus();
        if (status.equals("APPROVED") || status.equals("REJECTED"))
            throw new RuntimeException("Cannot modify accepted or rejected project");

        CreditPack pack = project.getCreditPack();
        Double guarantorAmount = extractGuarantorAmount(dynamicFields);

        if (pack.getMinGuarantorAmount() != null && pack.getMinGuarantorAmount() > 0) {
            if (guarantorAmount == null || guarantorAmount < pack.getMinGuarantorAmount()) {
                throw new RuntimeException(String.format(
                        "Montant garant insuffisant. Minimum requis : %.0f DT.",
                        pack.getMinGuarantorAmount()
                ));
            }
        }

        Double maxAmount = null;
        if (guarantorAmount != null && guarantorAmount > 0 && pack.getMaxRatioOnSalary() != null) {
            maxAmount = guarantorAmount * pack.getMaxRatioOnSalary() * CREDIT_MULTIPLIER;
        }

        project.setDynamicFields(toJson(dynamicFields));
        project.setGuarantorAmount(guarantorAmount);
        project.setMaxAmount(maxAmount);


        if (documents != null && !documents.isEmpty()) {
            documentRepository.deleteAll(
                    documentRepository.findByProject_ProjectId(project.getProjectId())
            );
            saveDocuments(documents, pack, project);
        }

        return projectRepository.save(project);
    }

    // ==================== DÉCISION ADMIN ====================
    public void applyDecision(Long projectId, String status, String adminComment, Long adminId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Projet introuvable"));

        String current = project.getStatus();
        if (!current.equals("DRAFT") && !current.equals("PENDING"))
            throw new RuntimeException("Ce projet a déjà été traité (" + current + ")");
        if (!status.equals("APPROVED") && !status.equals("REJECTED"))
            throw new RuntimeException("Statut invalide : " + status);

        project.setStatus(status);
        project.setAdminComment(adminComment != null ? adminComment.trim() : null);
        project.setDecisionDate(LocalDateTime.now());
        projectRepository.save(project);
    }

    // ==================== GETTERS ====================
    public List<ProjectResponseDTO> getAllProjectsDTO() {
        return projectRepository.findAll().stream().map(this::toDTO).toList();
    }

    public List<ProjectResponseDTO> getProjectsByUserDTO(Long userId) {
        if (userRepository.findById(userId).isEmpty()) return List.of();
        return projectRepository.findByUser_UserId(userId).stream().map(this::toDTO).toList();
    }

    public ProjectResponseDTO getProjectByIdDTO(Long id, Long userId) {
        Project p = getProjectById(id, userId);
        return p == null ? null : toDTO(p);
    }

    public ProjectResponseDTO getProjectByIdAdmin(Long id) {
        return projectRepository.findById(id).map(this::toDTO).orElse(null);
    }

    public Project getProjectById(Long id, Long userId) {
        Optional<Project> opt = projectRepository.findById(id);
        if (opt.isEmpty()) return null;
        Project p = opt.get();
        return p.getUser().getUserId().equals(userId) ? p : null;
    }

    public List<Document> getDocumentsByProject(Long projectId) {
        return documentRepository.findByProject_ProjectId(projectId);
    }

    public void deleteProject(Long id, Long userId) {
        Project project = getProjectById(id, userId);
        if (project == null) throw new RuntimeException("Project not found");
        String status = project.getStatus();
        if (status.equals("APPROVED") || status.equals("REJECTED"))
            throw new RuntimeException("Impossible de supprimer une demande acceptée ou rejetée");
        documentRepository.deleteAll(documentRepository.findByProject_ProjectId(id));
        projectRepository.deleteById(id);
    }

    // ==================== CHECK DOUBLON ====================
    public boolean hasActiveRequestForPack(Long userId, Long packId) {
        List<String> rejected = List.of("REJECTED", "REFUSED", "REFUSE", "REJETE");
        return projectRepository.findByUser_UserIdAndCreditPack_PackId(userId, packId)
                .stream()
                .anyMatch(p -> !rejected.contains(
                        p.getStatus() == null ? "" : p.getStatus().toUpperCase()
                ));
    }

    // ==================== DOCUMENTS ====================
    /**
     * Sauvegarde les documents dans l'ordre des types requis par le pack.
     *
     * ★ Plus de doc garant séparé : les types GUARANT_SALARY_SLIP,
     *   PROPERTY_TITLE, etc. sont déjà dans pack.getDocuments().
     *   Le client upload exactement pack.documents.size() fichiers.
     */
    private void saveDocuments(List<MultipartFile> documents, CreditPack pack, Project project) {
        if (documents == null || documents.isEmpty()) return;

        List<String> requiredTypes = pack.getDocuments().stream()
                .map(d -> d.getDocumentType().name())
                .toList();

        if (documents.size() != requiredTypes.size()) {
            throw new RuntimeException(
                    "Nombre de documents incorrect : attendu " + requiredTypes.size() +
                            ", reçu " + documents.size()
            );
        }

        for (int i = 0; i < documents.size(); i++) {
            saveDocument(documents.get(i), project, DocumentType.valueOf(requiredTypes.get(i)));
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

    // ==================== HELPERS ====================
    private Double extractGuarantorAmount(Map<String, Object> dynamicFields) {
        if (dynamicFields == null) return null;
        Object raw = dynamicFields.get("guarantorAmount");
        if (raw == null) return null;
        try { return Double.parseDouble(raw.toString()); }
        catch (NumberFormatException e) { return null; }
    }

    // ==================== DTO ====================
    private ProjectResponseDTO toDTO(Project project) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.setProjectId(project.getProjectId());
        dto.setProjectName(project.getProjectName());
        dto.setStatus(project.getStatus());
        dto.setDynamicFields(project.getDynamicFields());
        dto.setAdminComment(project.getAdminComment());
        dto.setRequestDate(project.getRequestDate());
        dto.setDecisionDate(project.getDecisionDate());
        dto.setClientConfirmation(project.getClientConfirmation());
        dto.setCreatedAt(project.getCreatedAt());
        dto.setUpdatedAt(project.getUpdatedAt());
        dto.setGuarantorAmount(project.getGuarantorAmount());
        dto.setMaxAmount(project.getMaxAmount());
        dto.setCalculatedMaxAmount(

                        project.getMaxAmount()
        );

        if (project.getCreditPack() != null) {
            ProjectResponseDTO.CreditPackDTO packDTO = new ProjectResponseDTO.CreditPackDTO();
            packDTO.setPackId(project.getCreditPack().getPackId());
            packDTO.setName(project.getCreditPack().getName());
            packDTO.setSector(project.getCreditPack().getSector());
            packDTO.setMaxRatioOnSalary(project.getCreditPack().getMaxRatioOnSalary());
            packDTO.setMinGuarantorAmount(project.getCreditPack().getMinGuarantorAmount());
            dto.setCreditPack(packDTO);
        }
        return dto;
    }
}