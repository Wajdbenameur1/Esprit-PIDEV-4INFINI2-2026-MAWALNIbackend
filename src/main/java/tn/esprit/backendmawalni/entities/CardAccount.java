package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "card_accounts")
public class CardAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long accountId;

    @Column(unique = true, nullable = false)
    private String accountNumber;

    @Column(precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    private AccountStatus status;

    private LocalDateTime createdAt;

    // Relation vers l'utilisateur (obligatoire pour ta requête)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Relation vers les cartes fournisseurs (bidirectionnelle, sans cascade)
    @OneToMany(mappedBy = "cardAccount")
    private List<SupplierCard> supplierCards = new ArrayList<>();

    // Constructeur vide
    public CardAccount() {
    }

    // Getters & Setters
    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public void setStatus(AccountStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public List<SupplierCard> getSupplierCards() {
        return supplierCards;
    }

    public void setSupplierCards(List<SupplierCard> supplierCards) {
        this.supplierCards = supplierCards;
    }

    // Helpers (optionnels mais recommandés pour la cohérence)
    public void addSupplierCard(SupplierCard supplierCard) {
        supplierCards.add(supplierCard);
        supplierCard.setCardAccount(this);
    }

    public void removeSupplierCard(SupplierCard supplierCard) {
        supplierCards.remove(supplierCard);
        supplierCard.setCardAccount(null);
    }
}