package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import tn.esprit.backendmawalni.entities.enums.CardStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SupplierCardDTO {

    private Long supplierCardId;

    @NotBlank(message = "Le numéro de carte est obligatoire")
    @Pattern(regexp = "^[0-9]{16}$", message = "Le numéro de carte doit contenir exactement 16 chiffres")
    private String cardNumber;

    @NotNull(message = "Le solde est obligatoire")
    @DecimalMin(value = "0", message = "Le solde ne peut pas être négatif")
    @Digits(integer = 17, fraction = 2, message = "Format invalide (max 17 entiers, 2 décimales)")
    private BigDecimal balance;

    @NotNull(message = "Le statut est obligatoire")
    private CardStatus status;

    @NotNull(message = "La date d'émission est obligatoire")
    private LocalDate issueDate;

    @NotNull(message = "La date d'expiration est obligatoire")
    @Future(message = "La date d'expiration doit être dans le futur")
    private LocalDate expirationDate;

    @NotNull(message = "Le compte associé est obligatoire")
    private Long accountId;

    private String accountNumber;
    private Boolean isExpired;

    public SupplierCardDTO() {}

    public SupplierCardDTO(Long supplierCardId, String cardNumber, BigDecimal balance, CardStatus status,
                           LocalDate issueDate, LocalDate expirationDate, Long accountId,
                           String accountNumber, Boolean isExpired) {
        this.supplierCardId = supplierCardId;
        this.cardNumber = cardNumber;
        this.balance = balance;
        this.status = status;
        this.issueDate = issueDate;
        this.expirationDate = expirationDate;
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.isExpired = isExpired;
    }

    public Long getSupplierCardId() { return supplierCardId; }
    public void setSupplierCardId(Long supplierCardId) { this.supplierCardId = supplierCardId; }

    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public CardStatus getStatus() { return status; }
    public void setStatus(CardStatus status) { this.status = status; }

    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }

    public LocalDate getExpirationDate() { return expirationDate; }
    public void setExpirationDate(LocalDate expirationDate) { this.expirationDate = expirationDate; }

    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public Boolean getIsExpired() { return isExpired; }
    public void setIsExpired(Boolean isExpired) { this.isExpired = isExpired; }
}