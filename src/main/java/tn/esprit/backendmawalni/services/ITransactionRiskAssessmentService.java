package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.dto.TransactionRiskAssessmentDTO;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;

import java.math.BigDecimal;
import java.util.List;

public interface ITransactionRiskAssessmentService {

    // CRUD
    TransactionRiskAssessmentDTO createAssessment(TransactionRiskAssessmentDTO assessmentDTO);
    TransactionRiskAssessmentDTO getAssessmentById(Long id);
    TransactionRiskAssessmentDTO getAssessmentByTransaction(Long transactionId);
    List<TransactionRiskAssessmentDTO> getAllAssessments();
    TransactionRiskAssessmentDTO updateAssessment(Long id, TransactionRiskAssessmentDTO assessmentDTO);
    void deleteAssessment(Long id);

    // Requêtes métier
    List<TransactionRiskAssessmentDTO> getAssessmentsByRiskLevel(RiskLevel riskLevel);
    List<TransactionRiskAssessmentDTO> getFlaggedAssessments();
    List<TransactionRiskAssessmentDTO> getAssessmentsWithScoreGreaterThan(BigDecimal score);
    Long countAssessmentsByRiskLevel(RiskLevel riskLevel);
    List<TransactionRiskAssessmentDTO> getHighRiskFlaggedAssessments();

    // Évaluation automatique
    TransactionRiskAssessmentDTO assessTransaction(Long transactionId);
}