package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.ExpensesRequestDTO;
import tn.esprit.backendmawalni.dto.ExpensesResponseDTO;
import tn.esprit.backendmawalni.service.ExpensesService;
import tn.esprit.backendmawalni.service.ITransactionRiskAssessmentService;

import java.util.List;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class ExpensesController {

    private final ExpensesService service;

    // ─── GET ALL ───
    @GetMapping
    public ResponseEntity<List<ExpensesResponseDTO>> getAll() {
        return ResponseEntity.ok(service.getAllDTO());
    }

    // ─── GET BY ID ───
    @GetMapping("/{id}")
    public ResponseEntity<ExpensesResponseDTO> getById(@PathVariable Long id) {
        ExpensesResponseDTO dto = service.getByIdDTO(id);
        return dto != null ? ResponseEntity.ok(dto) : ResponseEntity.notFound().build();
    }

    // ─── CREATE ───
    @PostMapping
    public ResponseEntity<ExpensesResponseDTO> create(@RequestBody ExpensesRequestDTO dto) {
        return ResponseEntity.status(201).body(service.createFromDTO(dto));
    }

    // ─── UPDATE ───
    @PutMapping("/{id}")
    public ResponseEntity<ExpensesResponseDTO> update(@PathVariable Long id,
                                                      @RequestBody ExpensesRequestDTO dto) {
        ExpensesResponseDTO updated = service.updateFromDTO(id, dto);
        return updated != null ? ResponseEntity.ok(updated) : ResponseEntity.notFound().build();
    }

    // ─── DELETE ───
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        return service.delete(id) ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
