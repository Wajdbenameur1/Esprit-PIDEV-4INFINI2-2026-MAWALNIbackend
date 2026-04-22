package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CardAccountDTO {

    private Long accountId;

    @Pattern(
            regexp = "^MWL[0-9]{13}$",
            message = "Format invalide — doit commencer par 'MWL' suivi de 13 chiffres"
    )
    private String accountNumber;

    @DecimalMin(value = "0.00", inclusive = true, message = "Le solde ne peut pas être négatif")
    @Digits(integer = 17, fraction = 2, message = "Le solde doit avoir au maximum 2 décimales")
    private BigDecimal balance;

    private AccountStatus status;

    private LocalDateTime createdAt;
    private Integer numberOfCards;

    @Positive(message = "L'identifiant utilisateur doit être un nombre positif")
    private Long userId;

    // Photo de référence en base64 (pour l'inscription et la vérification faciale)
    private String referencePhoto;

    public CardAccountDTO() {}

    public Long getAccountId() { return accountId; }
    public void setAccountId(Long accountId) { this.accountId = accountId; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public AccountStatus getStatus() { return status; }
    public void setStatus(AccountStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Integer getNumberOfCards() { return numberOfCards; }
    public void setNumberOfCards(Integer numberOfCards) { this.numberOfCards = numberOfCards; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getReferencePhoto() { return referencePhoto; }
    public void setReferencePhoto(String referencePhoto) { this.referencePhoto = referencePhoto; }
}