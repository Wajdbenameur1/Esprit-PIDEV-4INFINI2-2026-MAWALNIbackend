package tn.esprit.backendmawalni.dto;

import tn.esprit.backendmawalni.entities.enums.RiskLevel;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionRiskAssessmentDTO {

    private Long riskAssessmentId;
    private RiskLevel riskLevel;
    private BigDecimal riskScore;
    private String riskFactors;
    private LocalDateTime assessmentDate;
    private Boolean isFlagged;
    private String notes;
    private Long transactionId;
    private BigDecimal transactionAmount;
    private String transactionDescription;

    public TransactionRiskAssessmentDTO() {
    }

    public TransactionRiskAssessmentDTO(Long riskAssessmentId, RiskLevel riskLevel, BigDecimal riskScore,
                                        String riskFactors, LocalDateTime assessmentDate, Boolean isFlagged,
                                        String notes, Long transactionId, BigDecimal transactionAmount,
                                        String transactionDescription) {
        this.riskAssessmentId = riskAssessmentId;
        this.riskLevel = riskLevel;
        this.riskScore = riskScore;
        this.riskFactors = riskFactors;
        this.assessmentDate = assessmentDate;
        this.isFlagged = isFlagged;
        this.notes = notes;
        this.transactionId = transactionId;
        this.transactionAmount = transactionAmount;
        this.transactionDescription = transactionDescription;
    }

    public Long getRiskAssessmentId() {
        return riskAssessmentId;
    }

    public void setRiskAssessmentId(Long riskAssessmentId) {
        this.riskAssessmentId = riskAssessmentId;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(RiskLevel riskLevel) {
        this.riskLevel = riskLevel;
    }

    public BigDecimal getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(BigDecimal riskScore) {
        this.riskScore = riskScore;
    }

    public String getRiskFactors() {
        return riskFactors;
    }

    public void setRiskFactors(String riskFactors) {
        this.riskFactors = riskFactors;
    }

    public LocalDateTime getAssessmentDate() {
        return assessmentDate;
    }

    public void setAssessmentDate(LocalDateTime assessmentDate) {
        this.assessmentDate = assessmentDate;
    }

    public Boolean getIsFlagged() {
        return isFlagged;
    }

    public void setIsFlagged(Boolean isFlagged) {
        this.isFlagged = isFlagged;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Long getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(Long transactionId) {
        this.transactionId = transactionId;
    }

    public BigDecimal getTransactionAmount() {
        return transactionAmount;
    }

    public void setTransactionAmount(BigDecimal transactionAmount) {
        this.transactionAmount = transactionAmount;
    }

    public String getTransactionDescription() {
        return transactionDescription;
    }

    public void setTransactionDescription(String transactionDescription) {
        this.transactionDescription = transactionDescription;
    }
}