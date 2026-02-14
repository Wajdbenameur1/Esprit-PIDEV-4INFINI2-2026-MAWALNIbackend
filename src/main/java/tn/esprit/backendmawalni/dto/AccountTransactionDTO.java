package tn.esprit.backendmawalni.dto;

import tn.esprit.backendmawalni.entities.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AccountTransactionDTO {

    private Long transactionId;
    private BigDecimal amount;
    private TransactionType transactionType;
    private LocalDateTime transactionDate;
    private String description;
    private Long supplierCardId;

    public AccountTransactionDTO() {
    }

    public AccountTransactionDTO(Long transactionId, BigDecimal amount, TransactionType transactionType,
                                 LocalDateTime transactionDate, String description, Long supplierCardId) {
        this.transactionId = transactionId;
        this.amount = amount;
        this.transactionType = transactionType;
        this.transactionDate = transactionDate;
        this.description = description;
        this.supplierCardId = supplierCardId;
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

    public Long getSupplierCardId() {
        return supplierCardId;
    }

    public void setSupplierCardId(Long supplierCardId) {
        this.supplierCardId = supplierCardId;
    }
}