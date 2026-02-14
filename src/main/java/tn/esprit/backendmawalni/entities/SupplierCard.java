package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import tn.esprit.backendmawalni.entities.enums.CardStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class SupplierCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long supplierCardId;

    private String cardNumber;

    private BigDecimal balance;

    @Enumerated(EnumType.STRING)
    private CardStatus status;

    private LocalDate issueDate;

    private LocalDate expirationDate;

    @ManyToOne
    @JoinColumn(name = "account_id")
    private CardAccount cardAccount;

    // @OneToMany(mappedBy = "supplierCard")
    // private List<AccountTransaction> accountTransactions;

    public SupplierCard() {
    }

    public Long getSupplierCardId() {
        return supplierCardId;
    }

    public void setSupplierCardId(Long supplierCardId) {
        this.supplierCardId = supplierCardId;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public CardStatus getStatus() {
        return status;
    }

    public void setStatus(CardStatus status) {
        this.status = status;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(LocalDate issueDate) {
        this.issueDate = issueDate;
    }

    public LocalDate getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(LocalDate expirationDate) {
        this.expirationDate = expirationDate;
    }

    public CardAccount getCardAccount() {
        return cardAccount;
    }

    public void setCardAccount(CardAccount cardAccount) {
        this.cardAccount = cardAccount;
    }

    // COMMENTÉ TEMPORAIREMENT
    // public List<AccountTransaction> getAccountTransactions() {
    //     return accountTransactions;
    // }
    //
    // public void setAccountTransactions(List<AccountTransaction> accountTransactions) {
    //     this.accountTransactions = accountTransactions;
    // }
}