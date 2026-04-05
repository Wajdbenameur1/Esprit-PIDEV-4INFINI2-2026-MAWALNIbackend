package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CardAccountDTO {

    private Long accountId;

    /**
     * Format imposé : ACC + 10 chiffres
     * Cohérent avec generateAccountNumber() dans le service
     * ✅ ACC0000000001  ❌ AB  ❌ acc123  ❌ ACC123
     */
    @NotBlank(message = "Le numéro de compte est obligatoire")
    @Pattern(
            regexp = "^MWL[0-9]{13}$",
            message = "Format invalide — doit commencer par 'MWL' suivi de 13 chiffres (ex: MWL4220261712037)"
    )
    private String accountNumber;


    /**
     * Solde initial peut être 0 (nouveau client sans fonds)
     * Jamais négatif — impossible d'ouvrir un compte avec une dette
     * Précision DB : 19 entiers, 2 décimales
     */
    @NotNull(message = "Le solde initial est obligatoire")
    @DecimalMin(value = "0.00", inclusive = true, message = "Le solde ne peut pas être négatif")
    @Digits(integer = 17, fraction = 2, message = "Le solde doit avoir au maximum 2 décimales")
    private BigDecimal balance;

    /**
     * Statut obligatoire : ACTIVE | SUSPENDED | CLOSED
     * Un compte doit avoir un statut défini dès la création
     */
    @NotNull(message = "Le statut est obligatoire (ACTIVE, SUSPENDED ou CLOSED)")
    private AccountStatus status;

    // Champs en lecture seule — renvoyés par l'API, jamais envoyés par le client
    private LocalDateTime createdAt;
    private Integer numberOfCards;

    /**
     * userId : optionnel à la création
     * La colonne user_id est NOT NULL en DB mais géré côté service
     * Si fourni, doit être positif
     */
    @Positive(message = "L'identifiant utilisateur doit être un nombre positif")
    private Long userId;

    public CardAccountDTO() {}

    // Getters & Setters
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