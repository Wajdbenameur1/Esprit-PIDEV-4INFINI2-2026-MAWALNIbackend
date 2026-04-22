package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.TransactionRiskAssessment;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRiskAssessmentRepository extends JpaRepository<TransactionRiskAssessment, Long> {

    // Trouver l'évaluation par transaction
    Optional<TransactionRiskAssessment> findByTransactionTransactionId(Long transactionId);

    // Trouver les évaluations par niveau de risque
    List<TransactionRiskAssessment> findByRiskLevel(RiskLevel riskLevel);

    // Trouver les transactions signalées
    List<TransactionRiskAssessment> findByIsFlaggedTrue();

    // Trouver les évaluations avec un score supérieur à
    List<TransactionRiskAssessment> findByRiskScoreGreaterThan(BigDecimal score);

    // Compter les transactions par niveau de risque
    @Query("SELECT COUNT(tra) FROM TransactionRiskAssessment tra WHERE tra.riskLevel = :riskLevel")
    Long countByRiskLevel(@Param("riskLevel") RiskLevel riskLevel);

    // Trouver les transactions à risque élevé non traitées
    @Query("SELECT tra FROM TransactionRiskAssessment tra WHERE tra.riskLevel IN ('HIGH', 'CRITICAL') AND tra.isFlagged = true")
    List<TransactionRiskAssessment> findHighRiskFlaggedAssessments();

    @Query("SELECT t FROM TransactionRiskAssessment t " +
            "WHERE t.transaction.supplierCard.supplierCardId = :cardId " +
            "ORDER BY t.assessmentDate DESC " +
            "LIMIT 30")
    List<TransactionRiskAssessment> findLast30ByCardId(@Param("cardId") Long cardId);

    // DSO-C1 — dernier assessment d'une transaction donnée (pour règle HIGH/CRITICAL)
    Optional<TransactionRiskAssessment> findTopByTransactionOrderByAssessmentDateDesc(AccountTransaction transaction);
}