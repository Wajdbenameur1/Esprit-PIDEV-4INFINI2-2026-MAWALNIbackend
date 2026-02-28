package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import tn.esprit.backendmawalni.entities.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AccountTransactionDTO {

    private Long transactionId;

    @NotNull(message = "Le montant est obligatoire")
    @DecimalMin(value = "0.01", message = "Le montant doit être supérieur à 0")
    @Digits(integer = 17, fraction = 2, message = "Format invalide (max 17 entiers, 2 décimales)")
    private BigDecimal amount;

    @NotNull(message = "Le type de transaction est obligatoire")
    private TransactionType transactionType;

    private LocalDateTime transactionDate;

    @NotBlank(message = "La description est obligatoire")
    @Size(max = 255, message = "La description ne peut pas dépasser 255 caractères")
    private String description;

    @NotNull(message = "La carte fournisseur est obligatoire")
    private Long supplierCardId;

    public AccountTransactionDTO() {}

    public AccountTransactionDTO(Long transactionId, BigDecimal amount, TransactionType transactionType,
                                 LocalDateTime transactionDate, String description, Long supplierCardId) {
        this.transactionId = transactionId;
        this.amount = amount;
        this.transactionType = transactionType;
        this.transactionDate = transactionDate;
        this.description = description;
        this.supplierCardId = supplierCardId;
    }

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
}