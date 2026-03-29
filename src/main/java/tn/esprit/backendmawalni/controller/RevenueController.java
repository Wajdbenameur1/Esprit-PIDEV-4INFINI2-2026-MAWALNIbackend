package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.RevenueRequestDTO;
import tn.esprit.backendmawalni.dto.RevenueResponseDTO;
import tn.esprit.backendmawalni.service.RevenueService;

import java.util.List;

@RestController
@RequestMapping("/api/revenues")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class RevenueController {

    private final RevenueService service;

    // ─── GET ALL ───
    @GetMapping
    public ResponseEntity<List<RevenueResponseDTO>> getAll() {
        return ResponseEntity.ok(service.getAllDTO());
    }

    // ─── GET BY ID ───
    @GetMapping("/{id}")
    public ResponseEntity<RevenueResponseDTO> getById(@PathVariable Long id) {
        RevenueResponseDTO dto = service.getByIdDTO(id);
        return dto != null ? ResponseEntity.ok(dto) : ResponseEntity.notFound().build();
    }

    // ─── CREATE ───
    @PostMapping
    public ResponseEntity<RevenueResponseDTO> create(@RequestBody RevenueRequestDTO dto) {
        return ResponseEntity.status(201).body(service.createFromDTO(dto));
    }

    // ─── UPDATE ───
    @PutMapping("/{id}")
    public ResponseEntity<RevenueResponseDTO> update(@PathVariable Long id,
                                                     @RequestBody RevenueRequestDTO dto) {
        RevenueResponseDTO updated = service.updateFromDTO(id, dto);
        return updated != null ? ResponseEntity.ok(updated) : ResponseEntity.notFound().build();
    }

    // ─── DELETE ───
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return service.delete(id) ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}