package tn.esprit.backendmawalni.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.ProjectResponseDTO;
import tn.esprit.backendmawalni.entities.Document;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ProjectService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService   projectService;
    private final UserRepository   userRepository;
    private final ObjectMapper     objectMapper;

    // ==================== CREATION ====================
    @PostMapping(value = "/{packId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createProject(
            @PathVariable Long packId,
            @RequestPart("project") String projectJson,
            @RequestPart(value = "documents", required = false) List<MultipartFile> documents,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            User user = userRepository.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

            // ── Vérification unicité : un client ne peut avoir qu'une seule demande
            //    active (non rejetée) par pack ──────────────────────────────────────
            boolean hasActive = projectService.hasActiveRequestForPack(user.getUserId(), packId);
            if (hasActive) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of(
                                "success", false,
                                "message", "Vous avez déjà une demande en cours pour ce pack. " +
                                        "Vous ne pouvez soumettre qu'une seule demande par pack."
                        ));
            }

            Map<String, Object> dynamicFields = objectMapper.readValue(projectJson, new TypeReference<>() {});
            dynamicFields.put("__userId", user.getUserId());

            Project project = projectService.createProject(packId, dynamicFields, documents, user.getUserId());
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(projectService.getProjectByIdDTO(project.getProjectId(), user.getUserId()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // ==================== MISE A JOUR ====================
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> updateProject(
            @PathVariable Long id,
            @RequestPart("project") String projectJson,
            @RequestPart(value = "documents", required = false) List<MultipartFile> documents,
            @AuthenticationPrincipal UserDetails userDetails) {

        try {
            User user = userRepository.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

            Map<String, Object> dynamicFields = objectMapper.readValue(projectJson, new TypeReference<>() {});
            Project project = projectService.updateProject(id, dynamicFields, documents, user.getUserId());
            return ResponseEntity.ok(projectService.getProjectByIdDTO(id, user.getUserId()));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // ==================== GET MY PROJECTS ====================
    @GetMapping("/my")
    public ResponseEntity<?> getMyProjects(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = userRepository.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

            List<ProjectResponseDTO> projects = projectService.getProjectsByUserDTO(user.getUserId());
            return ResponseEntity.ok(Map.of("success", true, "projects", projects));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Une erreur interne s'est produite"));
        }
    }

    // ==================== CHECK UNICITÉ PACK ==================
    /**
     * Retourne true si l'utilisateur connecté a déjà une demande active (non rejetée)
     * pour le pack donné. Utilisé par le front pour bloquer le bouton "Soumettre".
     *
     * GET /api/projects/check-duplicate/{packId}
     * Réponse : { "hasDuplicate": true|false }
     */
    @GetMapping("/check-duplicate/{packId}")
    public ResponseEntity<?> checkDuplicate(
            @PathVariable Long packId,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = userRepository.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

            boolean hasActive = projectService.hasActiveRequestForPack(user.getUserId(), packId);
            return ResponseEntity.ok(Map.of("hasDuplicate", hasActive));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // ==================== GET BY ID ====================
    @GetMapping("/{id}")
    public ResponseEntity<?> getProjectById(@PathVariable Long id,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

        ProjectResponseDTO dto = projectService.getProjectByIdDTO(id, user.getUserId());
        if (dto == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "message", "Projet introuvable"));
        }
        return ResponseEntity.ok(dto);
    }

    // ==================== DELETE ====================
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProject(@PathVariable Long id,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        try {
            User user = userRepository.findByEmail(userDetails.getUsername())
                    .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

            projectService.deleteProject(id, user.getUserId());
            return ResponseEntity.ok(Map.of("success", true, "message", "Projet supprimé avec succès"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // ==================== DOCUMENTS ====================
    @GetMapping("/{id}/documents")
    public ResponseEntity<List<Document>> getDocumentsByProject(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.getDocumentsByProject(id));
    }

    // ==================== ALL (ADMIN) ====================
    @GetMapping("/all")
    public ResponseEntity<?> getAllProjects() {
        try {
            List<ProjectResponseDTO> projects = projectService.getAllProjectsDTO();
            return ResponseEntity.ok(Map.of("success", true, "projects", projects));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Erreur interne"));
        }
    }

    // ==================== GET BY ID (ADMIN) ====================
    @GetMapping("/admin/{id}")
    public ResponseEntity<?> getProjectByIdAdmin(@PathVariable Long id) {
        try {
            ProjectResponseDTO dto = projectService.getProjectByIdAdmin(id);
            if (dto == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("success", false, "message", "Projet introuvable"));
            }
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // ==================== DÉCISION ADMIN ====================
    @PutMapping("/{id}/decision")
    public ResponseEntity<?> decideProject(
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String adminComment,
            @RequestParam Long adminId) {
        try {
            projectService.applyDecision(id, status, adminComment, adminId);
            return ResponseEntity.ok(Map.of("success", true, "message", "Décision enregistrée"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
