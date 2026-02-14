package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class CardAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long accountId;

    private String accountNumber;

    private BigDecimal balance;

    @Enumerated(EnumType.STRING)
    private AccountStatus status;

    private LocalDateTime createdAt;

    // @OneToMany(mappedBy = "cardAccount")
    // private List<SupplierCard> supplierCards;

    public CardAccount() {
    }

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

    // COMMENTÉ TEMPORAIREMENT
    // public List<SupplierCard> getSupplierCards() {
    //     return supplierCards;
    // }
    //
    // public void setSupplierCards(List<SupplierCard> supplierCards) {
    //     this.supplierCards = supplierCards;
    // }
}