package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.InsuranceRequestDTO;
import tn.esprit.backendmawalni.dto.InsuranceResponseDTO;
import tn.esprit.backendmawalni.service.InsuranceService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/insurances")
@RequiredArgsConstructor
public class InsuranceController {

    private final InsuranceService insuranceService;

    // ── GET ALL ───────────────────────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<List<InsuranceResponseDTO>> getAllInsurances() {
        return ResponseEntity.ok(insuranceService.getAll());
    }

    // ── GET ONE ───────────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<InsuranceResponseDTO> getInsurance(@PathVariable Long id) {
        return ResponseEntity.ok(insuranceService.getById(id));
    }

    // ── CREATE (client — no userId needed, resolved from JWT) ─────────────────
    // Called by the Angular frontend during microloan plan confirmation
    @PostMapping("/my")
    public ResponseEntity<?> createForCurrentUser(@RequestBody InsuranceRequestDTO dto) {
        try {
            String email = currentEmail();
            InsuranceResponseDTO created = insuranceService.createForCurrentUser(dto, email);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── CREATE (admin — userId required in body) ──────────────────────────────
    @PostMapping
    public ResponseEntity<?> addInsurance(@RequestBody InsuranceRequestDTO dto) {
        try {
            return new ResponseEntity<>(insuranceService.create(dto), HttpStatus.CREATED);
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────
    @PutMapping("/{id}")
    public ResponseEntity<InsuranceResponseDTO> updateInsurance(
            @PathVariable Long id, @RequestBody InsuranceRequestDTO dto) {
        return ResponseEntity.ok(insuranceService.update(id, dto));
    }

    // ── DELETE ────────────────────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInsurance(@PathVariable Long id) {
        insuranceService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : null;
    }
}