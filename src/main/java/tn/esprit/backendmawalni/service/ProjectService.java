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

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository    projectRepository;
    private final CreditPackRepository creditPackRepository;
    private final UserRepository       userRepository;
    private final DocumentRepository   documentRepository;
    private final ObjectMapper         objectMapper;
    private final NotificationService  notificationService;
    private final EmailService         emailService; // ★ pour les emails client

    private static final double SALARY_MULTIPLIER = 5.0;
    private static final double ASSET_RATE        = 0.80;

    private String toJson(Map<String, Object> map) {
        try { return objectMapper.writeValueAsString(map); }
        catch (Exception e) { return map.toString(); }
    }

    // ==================== CREATION ====================
    public Project createProject(Long packId, Map<String, Object> dynamicFields,
                                 List<MultipartFile> documents, Long userId) {

        CreditPack pack = creditPackRepository.findById(packId)
                .orElseThrow(() -> new RuntimeException("Pack not found"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Double guarantorAmount = extractGuarantorAmount(dynamicFields);
        String guarantorType   = extractGuarantorType(dynamicFields);

        if (pack.getMinGuarantorAmount() != null && pack.getMinGuarantorAmount() > 0) {
            if (guarantorAmount == null || guarantorAmount < pack.getMinGuarantorAmount()) {
                throw new RuntimeException(String.format(
                        "Guarantor amount is insufficient. " +
                                "This pack requires a guarantor of at least %.0f DT (declared: %.0f DT).",
                        pack.getMinGuarantorAmount(),
                        guarantorAmount != null ? guarantorAmount : 0.0
                ));
            }
        }

        Double maxAmount = computeMaxAmount(guarantorAmount, guarantorType, pack);

        Project project = new Project();
        project.setProjectName(pack.getName() + " Request");
        project.setStatus("PENDING");
        project.setClientConfirmation(false);
        project.setDynamicFields(toJson(dynamicFields));
        project.setCreditPack(pack);
        project.setUser(user);
        project.setGuarantorAmount(guarantorAmount);
        project.setMaxAmount(maxAmount);

        project = projectRepository.save(project);
        saveDocuments(documents, pack, project);

        // Notification in-app à l'admin
        final Long projectId = project.getProjectId();
        final String clientName = user.getName() != null ? user.getName() : user.getEmail();
        try {
            notificationService.notifyAdminNewProject(projectId, clientName, pack.getName());
        } catch (Exception ignored) {}

        return project;
    }

    // ==================== UPDATE ====================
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
        String guarantorType   = extractGuarantorType(dynamicFields);

        if (pack.getMinGuarantorAmount() != null && pack.getMinGuarantorAmount() > 0) {
            if (guarantorAmount == null || guarantorAmount < pack.getMinGuarantorAmount()) {
                throw new RuntimeException(String.format(
                        "Insufficient guarantor amount. Minimum required: %.0f DT.",
                        pack.getMinGuarantorAmount()
                ));
            }
        }

        Double maxAmount = computeMaxAmount(guarantorAmount, guarantorType, pack);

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

    // ==================== ADMIN DECISION ====================
    /**
     * ★ Envoie un email HTML au CLIENT après chaque décision (approuvé ou rejeté).
     */
    public void applyDecision(Long projectId, String status, String adminComment, Long adminId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        String current = project.getStatus();
        if (!current.equals("DRAFT") && !current.equals("PENDING"))
            throw new RuntimeException("This project has already been processed (" + current + ")");
        if (!status.equals("APPROVED") && !status.equals("REJECTED"))
            throw new RuntimeException("Invalid status: " + status);

        project.setStatus(status);
        project.setAdminComment(adminComment != null ? adminComment.trim() : null);
        project.setDecisionDate(LocalDateTime.now());
        projectRepository.save(project);

        // Récupération des infos client
        User   client   = project.getUser();
        String packName = project.getCreditPack() != null ? project.getCreditPack().getName() : "Crédit";

        if (client != null && client.getEmail() != null) {
            String clientName = client.getName() != null ? client.getName() : client.getEmail();

            // ★ Notification in-app (déjà présente)
            try {
                if ("APPROVED".equals(status)) {
                    notificationService.notifyProjectApproved(client.getUserId(), projectId, packName);
                } else {
                    notificationService.notifyProjectRejected(client.getUserId(), projectId, packName, adminComment);
                }
            } catch (Exception ignored) {}

            // ★ Email HTML au client selon la décision
            try {
                if ("APPROVED".equals(status)) {
                    emailService.sendProjectApprovedEmail(
                            client.getEmail(),
                            clientName,
                            projectId,
                            packName,
                            project.getMaxAmount(),
                            adminComment
                    );
                } else {
                    emailService.sendProjectRejectedEmail(
                            client.getEmail(),
                            clientName,
                            projectId,
                            packName,
                            adminComment
                    );
                }
            } catch (Exception ignored) { /* ne pas bloquer la décision */ }
        }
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
            throw new RuntimeException("Cannot delete an approved or rejected request");
        documentRepository.deleteAll(documentRepository.findByProject_ProjectId(id));
        projectRepository.deleteById(id);
    }

    public boolean hasActiveRequestForPack(Long userId, Long packId) {
        List<String> rejected = List.of("REJECTED", "REFUSED", "REFUSE", "REJETE");
        return projectRepository.findByUser_UserIdAndCreditPack_PackId(userId, packId)
                .stream()
                .anyMatch(p -> !rejected.contains(
                        p.getStatus() == null ? "" : p.getStatus().toUpperCase()
                ));
    }

    // ==================== CALCUL MONTANT MAX ====================
    private Double computeMaxAmount(Double guarantorAmount, String guarantorType, CreditPack pack) {
        if (guarantorAmount == null || guarantorAmount <= 0) return null;
        if ("ASSET".equalsIgnoreCase(guarantorType)) {
            return guarantorAmount * ASSET_RATE;
        } else {
            if (pack.getMaxRatioOnSalary() == null) return null;
            return guarantorAmount * pack.getMaxRatioOnSalary() * SALARY_MULTIPLIER;
        }
    }

    // ==================== DOCUMENTS ====================
    private void saveDocuments(List<MultipartFile> documents, CreditPack pack, Project project) {
        if (documents == null || documents.isEmpty()) return;

        List<String> requiredTypes = pack.getDocuments().stream()
                .map(d -> d.getDocumentType().name())
                .toList();

        if (documents.size() != requiredTypes.size()) {
            throw new RuntimeException(
                    "Incorrect number of documents: expected " + requiredTypes.size() +
                            ", received " + documents.size()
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
            throw new RuntimeException("Error saving document", e);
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

    private String extractGuarantorType(Map<String, Object> dynamicFields) {
        if (dynamicFields == null) return "SALARY";
        Object raw = dynamicFields.get("guarantorType");
        return "ASSET".equalsIgnoreCase(String.valueOf(raw)) ? "ASSET" : "SALARY";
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
        dto.setCalculatedMaxAmount(project.getMaxAmount());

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