package tn.esprit.backendmawalni.controllers;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.ApiResponse;
import tn.esprit.backendmawalni.dto.TransactionRiskAssessmentDTO;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;
import tn.esprit.backendmawalni.services.ITransactionRiskAssessmentService;

import java.util.List;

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

    @PostMapping
    public ResponseEntity<ApiResponse<TransactionRiskAssessmentDTO>> createAssessment(
            @Valid @RequestBody TransactionRiskAssessmentDTO assessmentDTO) {
        log.info("REST request to create risk assessment");
        TransactionRiskAssessmentDTO created = assessmentService.createAssessment(assessmentDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Évaluation de risque créée avec succès"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TransactionRiskAssessmentDTO>>> getAllAssessments() {
        log.info("REST request to get all risk assessments");
        List<TransactionRiskAssessmentDTO> assessments = assessmentService.getAllAssessments();
        return ResponseEntity.ok(ApiResponse.success(assessments, assessments.size() + " évaluation(s) trouvée(s)"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TransactionRiskAssessmentDTO>> getAssessmentById(@PathVariable Long id) {
        log.info("REST request to get risk assessment with ID: {}", id);
        return ResponseEntity.ok(ApiResponse.success(assessmentService.getAssessmentById(id)));
    }

    @GetMapping("/transaction/{transactionId}")
    public ResponseEntity<ApiResponse<TransactionRiskAssessmentDTO>> getAssessmentByTransaction(
            @PathVariable Long transactionId) {
        log.info("REST request to get risk assessment for transaction ID: {}", transactionId);
        return ResponseEntity.ok(ApiResponse.success(assessmentService.getAssessmentByTransaction(transactionId)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TransactionRiskAssessmentDTO>> updateAssessment(
            @PathVariable Long id,
            @Valid @RequestBody TransactionRiskAssessmentDTO assessmentDTO) {
        log.info("REST request to update risk assessment with ID: {}", id);
        return ResponseEntity.ok(ApiResponse.success(assessmentService.updateAssessment(id, assessmentDTO), "Évaluation mise à jour avec succès"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteAssessment(@PathVariable Long id) {
        log.info("REST request to delete risk assessment with ID: {}", id);
        assessmentService.deleteAssessment(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Évaluation supprimée avec succès"));
    }

    @GetMapping("/risk-level/{riskLevel}")
    public ResponseEntity<ApiResponse<List<TransactionRiskAssessmentDTO>>> getAssessmentsByRiskLevel(
            @PathVariable RiskLevel riskLevel) {
        log.info("REST request to get assessments with risk level: {}", riskLevel);
        return ResponseEntity.ok(ApiResponse.success(assessmentService.getAssessmentsByRiskLevel(riskLevel)));
    }

    @GetMapping("/flagged")
    public ResponseEntity<ApiResponse<List<TransactionRiskAssessmentDTO>>> getFlaggedAssessments() {
        log.info("REST request to get flagged assessments");
        return ResponseEntity.ok(ApiResponse.success(assessmentService.getFlaggedAssessments()));
    }

    @GetMapping("/high-risk-flagged")
    public ResponseEntity<ApiResponse<List<TransactionRiskAssessmentDTO>>> getHighRiskFlaggedAssessments() {
        log.info("REST request to get high risk flagged assessments");
        return ResponseEntity.ok(ApiResponse.success(assessmentService.getHighRiskFlaggedAssessments()));
    }

    @PostMapping("/assess-transaction/{transactionId}")
    public ResponseEntity<ApiResponse<TransactionRiskAssessmentDTO>> assessTransaction(
            @PathVariable Long transactionId) {
        log.info("REST request to auto-assess transaction with ID: {}", transactionId);
        TransactionRiskAssessmentDTO assessment = assessmentService.assessTransaction(transactionId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(assessment, "Transaction évaluée avec succès"));
    }
}