package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import tn.esprit.backendmawalni.entities.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class AccountTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long transactionId;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private TransactionType transactionType;

    private LocalDateTime transactionDate;

    private String description;

    @ManyToOne
    @JoinColumn(name = "supplier_card_id")
    private SupplierCard supplierCard;

    // @OneToOne(mappedBy = "transaction")
    // private TransactionRiskAssessment transactionRiskAssessment;

    public AccountTransaction() {
    }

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

    // COMMENTÉ TEMPORAIREMENT
    // public TransactionRiskAssessment getTransactionRiskAssessment() {
    //     return transactionRiskAssessment;
    // }
    //
    // public void setTransactionRiskAssessment(TransactionRiskAssessment transactionRiskAssessment) {
    //     this.transactionRiskAssessment = transactionRiskAssessment;
    // }
}