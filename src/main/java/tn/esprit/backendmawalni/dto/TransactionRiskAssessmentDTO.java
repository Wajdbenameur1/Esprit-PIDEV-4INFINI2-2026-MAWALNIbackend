package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionRiskAssessmentDTO {

    private Long riskAssessmentId;

    /**
     * Niveau de risque : LOW | MEDIUM | HIGH | CRITICAL
     * Cohérent avec l'enum RiskLevel dans votre entité
     */
    @NotNull(message = "Le niveau de risque est obligatoire (LOW, MEDIUM, HIGH ou CRITICAL)")
    private RiskLevel riskLevel;

    /**
     * Score de risque : entre 0.00 et 100.00
     * Cohérent avec l'entité : @Column(precision=5, scale=2)
     * 0   = transaction totalement sûre
     * 100 = transaction extrêmement suspecte
     *
     * Cohérence avec riskLevel (vérifiée dans le service) :
     *   LOW      → score  0 - 25
     *   MEDIUM   → score 26 - 50
     *   HIGH     → score 51 - 75
     *   CRITICAL → score 76 - 100
     *
     * ✅ 0.00  ✅ 45.50  ✅ 100.00  ❌ -1  ❌ 100.01
     */
    @NotNull(message = "Le score de risque est obligatoire")
    @DecimalMin(value = "0.00", inclusive = true, message = "Le score de risque doit être entre 0 et 100")
    @DecimalMax(value = "100.00", inclusive = true, message = "Le score de risque ne peut pas dépasser 100")
    @Digits(integer = 3, fraction = 2, message = "Le score doit avoir au maximum 2 décimales")
    private BigDecimal riskScore;

    /**
     * Facteurs de risque : description des raisons du score
     * Optionnel mais fortement recommandé pour CRITICAL
     * Cohérent avec l'entité : @Column(length=500)
     * ✅ null  ✅ "Montant inhabituel, première transaction"  ❌ texte > 500 chars
     */
    @Size(max = 500, message = "Les facteurs de risque ne peuvent pas dépasser 500 caractères")
    private String riskFactors;

    /**
     * Date d'évaluation : assignée automatiquement par le service
     * Non envoyée par le client — en lecture seule dans la réponse
     */
    private LocalDateTime assessmentDate;

    /**
     * Signalement : obligatoire
     * true  = transaction nécessite une investigation manuelle
     * false = transaction peut être traitée automatiquement
     * ✅ true  ✅ false  ❌ null
     */
    @NotNull(message = "Le statut de signalement est obligatoire (true ou false)")
    private Boolean isFlagged;

    /**
     * Notes : commentaires libres de l'analyste
     * Optionnel — utile pour documenter les décisions manuelles
     * Cohérent avec l'entité : @Column(length=1000)
     * ✅ null  ✅ "Client vérifié, faux positif"  ❌ texte > 1000 chars
     */
    @Size(max = 1000, message = "Les notes ne peuvent pas dépasser 1000 caractères")
    private String notes;

    /**
     * Transaction associée : obligatoire
     * Cohérent avec l'entité : @JoinColumn(name="transaction_id", nullable=false, unique=true)
     * Relation OneToOne — une seule évaluation par transaction
     * ✅ 1  ✅ 42  ❌ 0  ❌ -1  ❌ null
     */
    @NotNull(message = "La transaction associée est obligatoire")
    @Positive(message = "L'identifiant de la transaction doit être un nombre positif")
    private Long transactionId;

    // Champs en lecture seule — informations de la transaction associée
    private BigDecimal transactionAmount;
    private String transactionDescription;
    private String transactionType;

    public TransactionRiskAssessmentDTO() {}

    // Getters & Setters
    public Long getRiskAssessmentId() { return riskAssessmentId; }
    public void setRiskAssessmentId(Long riskAssessmentId) { this.riskAssessmentId = riskAssessmentId; }
    public RiskLevel getRiskLevel() { return riskLevel; }
    public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }
    public BigDecimal getRiskScore() { return riskScore; }
    public void setRiskScore(BigDecimal riskScore) { this.riskScore = riskScore; }
    public String getRiskFactors() { return riskFactors; }
    public void setRiskFactors(String riskFactors) { this.riskFactors = riskFactors; }
    public LocalDateTime getAssessmentDate() { return assessmentDate; }
    public void setAssessmentDate(LocalDateTime assessmentDate) { this.assessmentDate = assessmentDate; }
    public Boolean getIsFlagged() { return isFlagged; }
    public void setIsFlagged(Boolean isFlagged) { this.isFlagged = isFlagged; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Long getTransactionId() { return transactionId; }
    public void setTransactionId(Long transactionId) { this.transactionId = transactionId; }
    public BigDecimal getTransactionAmount() { return transactionAmount; }
    public void setTransactionAmount(BigDecimal transactionAmount) { this.transactionAmount = transactionAmount; }
    public String getTransactionDescription() { return transactionDescription; }
    public void setTransactionDescription(String transactionDescription) { this.transactionDescription = transactionDescription; }
    public String getTransactionType() { return transactionType; }
    public void setTransactionType(String transactionType) { this.transactionType = transactionType; }
}