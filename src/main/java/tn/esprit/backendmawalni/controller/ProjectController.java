package tn.esprit.backendmawalni.controller;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.entities.Document;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.enums.ProjectStatus;
import tn.esprit.backendmawalni.repositories.ProjectRepository;
import tn.esprit.backendmawalni.services.ProjectService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectRepository projectRepository;

    // Injecter ObjectMapper explicitement (Spring le fournit automatiquement)
    @Autowired
    private ObjectMapper objectMapper;

    @PostMapping(value = "/{packId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Project> createProject(
            @PathVariable Long packId,
            @RequestPart("project") String projectJson,
            @RequestPart(value = "documents", required = false) List<MultipartFile> documents,
            @RequestParam Long userId) {

        try {
            Map<String, Object> dynamicFields = objectMapper.readValue(projectJson, new TypeReference<>() {});
            Project project = projectService.createProject(packId, dynamicFields, documents, userId);
            return ResponseEntity.status(HttpStatus.CREATED).body(project);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(null);
        }
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Project> updateProject(
            @PathVariable Long id,
            @RequestPart("project") String projectJson,
            @RequestPart(value = "documents", required = false) List<MultipartFile> documents,
            @RequestParam Long userId) {

        try {
            Map<String, Object> dynamicFields = objectMapper.readValue(projectJson, new TypeReference<>() {});
            Project project = projectService.updateProject(id, dynamicFields, documents, userId);
            return ResponseEntity.ok(project);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(null);
        }
    }

    @GetMapping("/my")
    public ResponseEntity<List<Project>> getMyProjects(@RequestParam Long userId) {
        return ResponseEntity.ok(projectService.getProjectsByUser(userId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteProject(@PathVariable Long id, @RequestParam Long userId) {
        try {
            Project project = projectService.getProjectById(id, userId);
            if (project == null) {
                return ResponseEntity.notFound().build();
            }

            ProjectStatus status = ProjectStatus.valueOf(project.getStatus());
            if (status == ProjectStatus.ACCEPTED || status == ProjectStatus.REJECTED) {
                return ResponseEntity
                        .status(HttpStatus.FORBIDDEN)
                        .body("Impossible de supprimer une demande acceptée ou rejetée");
            }

            projectRepository.deleteById(id);
            return ResponseEntity.ok("Projet supprimé avec succès");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body("Erreur lors de la suppression : " + e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Project> getProjectById(@PathVariable Long id, @RequestParam Long userId) {
        Project project = projectService.getProjectById(id, userId);
        if (project == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(project);
    }

    @GetMapping("/{id}/documents")
    public ResponseEntity<List<Document>> getDocumentsByProject(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.getDocumentsByProject(id));
    }
}