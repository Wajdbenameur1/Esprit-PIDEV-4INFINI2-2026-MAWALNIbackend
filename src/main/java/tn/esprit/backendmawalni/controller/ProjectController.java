package tn.esprit.backendmawalni.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.ProjectResponseDTO;
import tn.esprit.backendmawalni.entities.Document;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ProjectService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    // ==================== CREATION ====================
    @PostMapping(value = "/{packId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createProject(
            @PathVariable Long packId,
            @RequestPart("project") String projectJson,
            @RequestPart(value = "documents", required = false) List<MultipartFile> documents,
            @RequestParam Long userId) {
        try {
            Map<String, Object> dynamicFields = objectMapper.readValue(projectJson, new TypeReference<>() {});
            Project project = projectService.createProject(packId, dynamicFields, documents, userId);
            return ResponseEntity.status(HttpStatus.CREATED).body(projectService.getProjectByIdDTO(project.getProjectId(), userId));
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
            @RequestParam Long userId) {
        try {
            Map<String, Object> dynamicFields = objectMapper.readValue(projectJson, new TypeReference<>() {});
            Project project = projectService.updateProject(id, dynamicFields, documents, userId);
            return ResponseEntity.ok(projectService.getProjectByIdDTO(id, userId));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    // ==================== GET MY PROJECTS ====================
    @GetMapping("/my")
    public ResponseEntity<?> getMyProjects(@RequestParam Long userId) {
        try {
            if (userId == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "message", "userId manquant"));
            }

            List<ProjectResponseDTO> projects = projectService.getProjectsByUserDTO(userId);
            return ResponseEntity.ok(Map.of("success", true, "projects", projects));
        } catch(Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Une erreur interne s'est produite"));
        }
    }

    // ==================== GET / DELETE / DOCUMENTS ====================
    @GetMapping("/{id}")
    public ResponseEntity<?> getProjectById(@PathVariable Long id, @RequestParam Long userId) {
        ProjectResponseDTO dto = projectService.getProjectByIdDTO(id, userId);
        if (dto == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("success", false, "message", "Projet introuvable"));
        }
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProject(@PathVariable Long id, @RequestParam Long userId) {
        try {
            projectService.deleteProject(id, userId);
            return ResponseEntity.ok(Map.of("success", true, "message", "Projet supprimé avec succès"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @GetMapping("/{id}/documents")
    public ResponseEntity<List<Document>> getDocumentsByProject(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.getDocumentsByProject(id));
    }
}