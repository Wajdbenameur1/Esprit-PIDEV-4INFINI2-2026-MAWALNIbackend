package tn.esprit.backendmawalni.controllers;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.TransactionRiskAssessmentDTO;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;
import tn.esprit.backendmawalni.services.ITransactionRiskAssessmentService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/risk-assessments")
@CrossOrigin(origins = "*")
public class TransactionRiskAssessmentController {

    private static final Logger log = LoggerFactory.getLogger(TransactionRiskAssessmentController.class);

    private final ITransactionRiskAssessmentService assessmentService;

    @Autowired
    public TransactionRiskAssessmentController(ITransactionRiskAssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    // ── Gestion des erreurs de validation ─────────────────────────────────────
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            errors.put(field, message);
        });
        return errors;
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<TransactionRiskAssessmentDTO> createAssessment(
            @Valid @RequestBody TransactionRiskAssessmentDTO assessmentDTO) {
        log.info("REST request to create risk assessment");
        TransactionRiskAssessmentDTO createdAssessment = assessmentService.createAssessment(assessmentDTO);
        return new ResponseEntity<>(createdAssessment, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<TransactionRiskAssessmentDTO>> getAllAssessments() {
        log.info("REST request to get all risk assessments");
        List<TransactionRiskAssessmentDTO> assessments = assessmentService.getAllAssessments();
        return ResponseEntity.ok(assessments);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionRiskAssessmentDTO> getAssessmentById(@PathVariable Long id) {
        log.info("REST request to get risk assessment with ID: {}", id);
        TransactionRiskAssessmentDTO assessment = assessmentService.getAssessmentById(id);
        return ResponseEntity.ok(assessment);
    }

    @GetMapping("/transaction/{transactionId}")
    public ResponseEntity<TransactionRiskAssessmentDTO> getAssessmentByTransaction(
            @PathVariable Long transactionId) {
        log.info("REST request to get risk assessment for transaction ID: {}", transactionId);
        TransactionRiskAssessmentDTO assessment = assessmentService.getAssessmentByTransaction(transactionId);
        return ResponseEntity.ok(assessment);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionRiskAssessmentDTO> updateAssessment(
            @PathVariable Long id,
            @Valid @RequestBody TransactionRiskAssessmentDTO assessmentDTO) {
        log.info("REST request to update risk assessment with ID: {}", id);
        TransactionRiskAssessmentDTO updatedAssessment = assessmentService.updateAssessment(id, assessmentDTO);
        return ResponseEntity.ok(updatedAssessment);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAssessment(@PathVariable Long id) {
        log.info("REST request to delete risk assessment with ID: {}", id);
        assessmentService.deleteAssessment(id);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Évaluation de risque supprimée avec succès");
        response.put("assessmentId", id.toString());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/risk-level/{riskLevel}")
    public ResponseEntity<List<TransactionRiskAssessmentDTO>> getAssessmentsByRiskLevel(
            @PathVariable RiskLevel riskLevel) {
        log.info("REST request to get assessments with risk level: {}", riskLevel);
        List<TransactionRiskAssessmentDTO> assessments = assessmentService.getAssessmentsByRiskLevel(riskLevel);
        return ResponseEntity.ok(assessments);
    }

    @GetMapping("/flagged")
    public ResponseEntity<List<TransactionRiskAssessmentDTO>> getFlaggedAssessments() {
        log.info("REST request to get flagged assessments");
        List<TransactionRiskAssessmentDTO> assessments = assessmentService.getFlaggedAssessments();
        return ResponseEntity.ok(assessments);
    }

    @GetMapping("/high-risk-flagged")
    public ResponseEntity<List<TransactionRiskAssessmentDTO>> getHighRiskFlaggedAssessments() {
        log.info("REST request to get high risk flagged assessments");
        List<TransactionRiskAssessmentDTO> assessments = assessmentService.getHighRiskFlaggedAssessments();
        return ResponseEntity.ok(assessments);
    }

    @PostMapping("/assess-transaction/{transactionId}")
    public ResponseEntity<TransactionRiskAssessmentDTO> assessTransaction(
            @PathVariable Long transactionId) {
        log.info("REST request to auto-assess transaction with ID: {}", transactionId);
        TransactionRiskAssessmentDTO assessment = assessmentService.assessTransaction(transactionId);
        return new ResponseEntity<>(assessment, HttpStatus.CREATED);
    }
}