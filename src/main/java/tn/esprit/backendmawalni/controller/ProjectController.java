package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.ProjectRequestDTO;
import tn.esprit.backendmawalni.dto.ProjectResponseDTO;
import tn.esprit.backendmawalni.service.BlockedAccountService;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final BlockedAccountService.ProjectService projectService;

    // ─── GET ALL ───
    @GetMapping
    public ResponseEntity<List<ProjectResponseDTO>> getAll() {
        List<ProjectResponseDTO> projects = projectService.getAll();
        return ResponseEntity.ok(projects);
    }

    // ─── GET BY ID ───
    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponseDTO> getById(@PathVariable Long id) {
        ProjectResponseDTO project = projectService.getById(id);
        if (project != null) {
            return ResponseEntity.ok(project);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── CREATE ───
    @PostMapping
    public ResponseEntity<ProjectResponseDTO> create(@RequestBody ProjectRequestDTO dto) {
        ProjectResponseDTO created = projectService.create(dto);
        return ResponseEntity.status(201).body(created);
    }

    // ─── UPDATE ───
    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponseDTO> update(@PathVariable Long id,
                                                     @RequestBody ProjectRequestDTO dto) {
        ProjectResponseDTO updated = projectService.update(id, dto);
        if (updated != null) {
            return ResponseEntity.ok(updated);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── DELETE ───
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        boolean deleted = projectService.delete(id);
        if (deleted) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
