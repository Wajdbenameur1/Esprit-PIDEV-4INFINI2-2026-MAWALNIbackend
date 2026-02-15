package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.RepaymentRequestDTO;
import tn.esprit.backendmawalni.dto.RepaymentResponseDTO;
import tn.esprit.backendmawalni.service.RepaymentService;

import java.util.List;

@RestController
@RequestMapping("/api/repayments")
@RequiredArgsConstructor
public class RepaymentController {

    private final RepaymentService repaymentService;

    @GetMapping
    public ResponseEntity<List<RepaymentResponseDTO>> getAllRepayments() {
        return ResponseEntity.ok(repaymentService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RepaymentResponseDTO> getRepayment(@PathVariable Long id) {
        return ResponseEntity.ok(repaymentService.getById(id));
    }

    @PostMapping
    public ResponseEntity<RepaymentResponseDTO> addRepayment(@RequestBody RepaymentRequestDTO dto) {
        RepaymentResponseDTO created = repaymentService.create(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<RepaymentResponseDTO> updateRepayment(
            @PathVariable Long id,
            @RequestBody RepaymentRequestDTO dto) {
        return ResponseEntity.ok(repaymentService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRepayment(@PathVariable Long id) {
        repaymentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}