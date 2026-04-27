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

    Optional<TransactionRiskAssessment> findByTransactionTransactionId(Long transactionId);

    List<TransactionRiskAssessment> findByRiskLevel(RiskLevel riskLevel);

    List<TransactionRiskAssessment> findByIsFlaggedTrue();

    List<TransactionRiskAssessment> findByRiskScoreGreaterThan(BigDecimal score);

    @Query("SELECT COUNT(tra) FROM TransactionRiskAssessment tra WHERE tra.riskLevel = :riskLevel")
    Long countByRiskLevel(@Param("riskLevel") RiskLevel riskLevel);

    @Query("SELECT tra FROM TransactionRiskAssessment tra WHERE tra.riskLevel IN ('HIGH', 'CRITICAL') AND tra.isFlagged = true")
    List<TransactionRiskAssessment> findHighRiskFlaggedAssessments();

    @Query("SELECT t FROM TransactionRiskAssessment t " +
            "WHERE t.transaction.supplierCard.supplierCardId = :cardId " +
            "ORDER BY t.assessmentDate DESC " +
            "LIMIT 30")
    List<TransactionRiskAssessment> findLast30ByCardId(@Param("cardId") Long cardId);

    Optional<TransactionRiskAssessment> findTopByTransactionOrderByAssessmentDateDesc(AccountTransaction transaction);
}