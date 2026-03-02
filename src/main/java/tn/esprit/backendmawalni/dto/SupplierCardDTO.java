package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import tn.esprit.backendmawalni.entities.enums.CardStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SupplierCardDTO {

    private Long supplierCardId;

    /**
     * Numéro de carte : exactement 16 chiffres (norme internationale Visa/Mastercard)
     * Colonne DB : unique + not null
     * ✅ 1234567890123456  ❌ 123  ❌ ABCD1234567890123  ❌ 12345678901234567
     */
    @NotBlank(message = "Le numéro de carte est obligatoire")
    @Pattern(
            regexp = "^[0-9]{16}$",
            message = "Le numéro de carte doit contenir exactement 16 chiffres"
    )
    private String cardNumber;

    /**
     * Solde de la carte : peut être 0 (carte rechargeable non encore alimentée)
     * Jamais négatif — une carte prépayée ne peut pas être à découvert
     * Précision DB : 19 entiers, 2 décimales
     */
    @NotNull(message = "Le solde est obligatoire")
    @DecimalMin(value = "0.00", inclusive = true, message = "Le solde ne peut pas être négatif")
    @Digits(integer = 17, fraction = 2, message = "Le solde doit avoir au maximum 2 décimales")
    private BigDecimal balance;

    /**
     * Statut : ACTIVE | BLOCKED | EXPIRED
     */
    @NotNull(message = "Le statut est obligatoire (ACTIVE, BLOCKED ou EXPIRED)")
    private CardStatus status;

    /**
     * Date d'émission : aujourd'hui ou dans le passé
     * On ne peut pas pré-émettre une carte future
     * ✅ 2024-01-01  ✅ aujourd'hui  ❌ demain
     */
    @NotNull(message = "La date d'émission est obligatoire")
    @PastOrPresent(message = "La date d'émission ne peut pas être dans le futur")
    private LocalDate issueDate;

    /**
     * Date d'expiration : obligatoirement dans le futur
     * Cohérent avec CardStatus.EXPIRED — une carte expirée a une date passée
     * ✅ 2027-12-31  ❌ 2020-01-01  ❌ aujourd'hui
     */
    @NotNull(message = "La date d'expiration est obligatoire")
    @Future(message = "La date d'expiration doit être dans le futur")
    private LocalDate expirationDate;

    /**
     * Compte associé : obligatoire
     * Cohérent avec l'entité : @JoinColumn(name="account_id", nullable=false)
     * Une carte doit toujours appartenir à un CardAccount existant
     */
    @NotNull(message = "Le compte associé est obligatoire")
    @Positive(message = "L'identifiant du compte doit être un nombre positif")
    private Long accountId;

    // Champs en lecture seule — renvoyés par l'API, jamais envoyés par le client
    private String accountNumber;
    private Boolean isExpired;

    public SupplierCardDTO() {}

    // Getters & Setters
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