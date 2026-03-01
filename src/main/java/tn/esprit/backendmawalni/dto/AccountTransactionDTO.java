package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import tn.esprit.backendmawalni.entities.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AccountTransactionDTO {

    private Long transactionId;

    /**
     * Montant : strictement positif
     * Cohérent avec l'entité : @Column(precision=19, scale=2, nullable=false)
     * Une transaction de 0 DT n'a aucun sens métier
     * Plafond 100 000 DT : sécurité anti-fraude
     * ✅ 0.01  ✅ 250.00  ❌ 0.00  ❌ -50  ❌ 100001
     */
    @NotNull(message = "Le montant est obligatoire")
    @DecimalMin(value = "0.01", message = "Le montant doit être supérieur à 0")
    @DecimalMax(value = "100000.00", message = "Le montant ne peut pas dépasser 100 000 DT")
    @Digits(integer = 8, fraction = 2, message = "Le montant doit avoir au maximum 2 décimales")
    private BigDecimal amount;

    /**
     * Type : PURCHASE | MICROCREDIT | RECHARGE
     * Cohérent avec l'enum TransactionType dans votre entité
     */
    @NotNull(message = "Le type de transaction est obligatoire (PURCHASE, MICROCREDIT ou RECHARGE)")
    private TransactionType transactionType;

    /**
     * Date : assignée automatiquement par le service (LocalDateTime.now())
     * Non envoyée par le client — en lecture seule dans la réponse
     */
    private LocalDateTime transactionDate;

    /**
     * Description : obligatoire et significative
     * Minimum 3 chars : évite "ok" ou "x" comme description
     * Maximum 255 chars : cohérent avec la colonne DB (String sans @Column = VARCHAR(255))
     * ✅ "Achat supermarché"  ❌ ""  ❌ "ok"
     */
    @NotBlank(message = "La description est obligatoire")
    @Size(min = 3, message = "La description doit contenir au moins 3 caractères")
    @Size(max = 255, message = "La description ne peut pas dépasser 255 caractères")
    private String description;

    /**
     * Carte fournisseur : obligatoire
     * Cohérent avec l'entité : @JoinColumn(name="supplier_card_id", nullable=false)
     * La transaction doit être liée à une SupplierCard existante
     * ✅ 1  ✅ 42  ❌ 0  ❌ -1  ❌ null
     */
    @NotNull(message = "La carte fournisseur est obligatoire")
    @Positive(message = "L'identifiant de la carte doit être un nombre positif")
    private Long supplierCardId;

    // Champs en lecture seule — renvoyés par l'API, jamais envoyés par le client
    private Long riskAssessmentId;

    public AccountTransactionDTO() {}

    // Getters & Setters
    public Long getTransactionId() { return transactionId; }
    public void setTransactionId(Long transactionId) { this.transactionId = transactionId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public TransactionType getTransactionType() { return transactionType; }
    public void setTransactionType(TransactionType transactionType) { this.transactionType = transactionType; }
    public LocalDateTime getTransactionDate() { return transactionDate; }
    public void setTransactionDate(LocalDateTime transactionDate) { this.transactionDate = transactionDate; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getSupplierCardId() { return supplierCardId; }
    public void setSupplierCardId(Long supplierCardId) { this.supplierCardId = supplierCardId; }
    public Long getRiskAssessmentId() { return riskAssessmentId; }
    public void setRiskAssessmentId(Long riskAssessmentId) { this.riskAssessmentId = riskAssessmentId; }
}