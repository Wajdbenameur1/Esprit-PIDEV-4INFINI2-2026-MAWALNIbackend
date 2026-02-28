package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CardAccountDTO {

    private Long accountId;

    @NotBlank(message = "Le numéro de compte est obligatoire")
    @Pattern(regexp = "^[A-Z0-9]{10,20}$", message = "Le numéro doit contenir entre 10 et 20 caractères alphanumériques majuscules")
    private String accountNumber;

    @NotNull(message = "Le solde est obligatoire")
    @DecimalMin(value = "0", message = "Le solde ne peut pas être négatif")
    @Digits(integer = 17, fraction = 2, message = "Format invalide (max 17 entiers, 2 décimales)")
    private BigDecimal balance;

    @NotNull(message = "Le statut est obligatoire")
    private AccountStatus status;

    private LocalDateTime createdAt;
    private Integer numberOfCards;

    private Long userId;

    /** Groupe pour la création (userId requis). Pour update, userId peut être absent. */
    public interface CreateValidation {}

    public CardAccountDTO() {}

    public CardAccountDTO(Long accountId, String accountNumber, BigDecimal balance,
                          AccountStatus status, LocalDateTime createdAt, Integer numberOfCards) {
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.status = status;
        this.createdAt = createdAt;
        this.numberOfCards = numberOfCards;
    }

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
}