package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.InsuranceRequestDTO;
import tn.esprit.backendmawalni.dto.InsuranceResponseDTO;
import tn.esprit.backendmawalni.service.InsuranceService;

import java.util.List;

@RestController
@RequestMapping("/api/insurances")
//@RequiredArgsConstructor
public class InsuranceController {
    private final InsuranceService insuranceService;
    public InsuranceController(InsuranceService insuranceService) {
        this.insuranceService = insuranceService;
    }

    // GET ALL
    @GetMapping
    public ResponseEntity<List<InsuranceResponseDTO>> getAllInsurances() {
        return ResponseEntity.ok(insuranceService.getAll());
    }

    // GET ONE
    @GetMapping("/{id}")
    public ResponseEntity<InsuranceResponseDTO> getInsurance(@PathVariable Long id) {
        return ResponseEntity.ok(insuranceService.getById(id));
    }

    // CREATE / ADD
    @PostMapping
    public ResponseEntity<InsuranceResponseDTO> addInsurance(
            @RequestBody InsuranceRequestDTO dto) {
        InsuranceResponseDTO created = insuranceService.create(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<InsuranceResponseDTO> updateInsurance(
            @PathVariable Long id,
            @RequestBody InsuranceRequestDTO dto) {
        InsuranceResponseDTO updated = insuranceService.update(id, dto);
        return ResponseEntity.ok(updated);
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInsurance(@PathVariable Long id) {
        insuranceService.delete(id);
        return ResponseEntity.noContent().build();
    }
}