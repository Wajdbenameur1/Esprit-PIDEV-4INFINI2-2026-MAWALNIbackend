package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import tn.esprit.backendmawalni.entities.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "account_transactions")
public class AccountTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long transactionId;

    @Column(precision = 19, scale = 2, nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private TransactionType transactionType;

    private LocalDateTime transactionDate;

    private String description;

    @Column(name = "cashback_applied", precision = 19, scale = 3)
    private BigDecimal cashbackApplied = BigDecimal.ZERO;

    @Column(name = "is_partner_transaction")
    private Boolean isPartnerTransaction = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_card_id", nullable = false)
    private SupplierCard supplierCard;

    @OneToOne
    @JoinColumn(name = "risk_assessment_id")  // ← FK pour la relation OneToOne, pas de mappedBy
    private TransactionRiskAssessment riskAssessment;

    // Constructeurs
    public AccountTransaction() {
    }

    // Getters & Setters
    public Long getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(Long transactionId) {
        this.transactionId = transactionId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDateTime transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public SupplierCard getSupplierCard() {
        return supplierCard;
    }

    public void setSupplierCard(SupplierCard supplierCard) {
        this.supplierCard = supplierCard;
    }

    public TransactionRiskAssessment getRiskAssessment() {
        return riskAssessment;
    }

    public void setRiskAssessment(TransactionRiskAssessment riskAssessment) {
        this.riskAssessment = riskAssessment;
    }
    public BigDecimal getCashbackApplied() { return cashbackApplied; }
    public void setCashbackApplied(BigDecimal cashbackApplied) { this.cashbackApplied = cashbackApplied; }

    public Boolean getIsPartnerTransaction() { return isPartnerTransaction; }
    public void setIsPartnerTransaction(Boolean isPartnerTransaction) { this.isPartnerTransaction = isPartnerTransaction; }

}
