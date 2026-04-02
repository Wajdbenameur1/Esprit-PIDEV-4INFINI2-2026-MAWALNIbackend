package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import tn.esprit.backendmawalni.entities.enums.CardStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "supplier_cards")
public class SupplierCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long supplierCardId;

    @Column(unique = true, nullable = false)
    private String cardNumber;

    @Column(precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    private CardStatus status;

    private LocalDate issueDate;

    private LocalDate expirationDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private CardAccount cardAccount;

    @OneToMany
    @JoinColumn(name = "supplier_card_id")
    private List<AccountTransaction> accountTransactions = new ArrayList<>();

    @ManyToOne
    private User user;

    @OneToMany(mappedBy = "supplierCard", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnoreProperties({"supplierCard", "command", "hibernateLazyInitializer", "handler"})
    private List<Payment> payments = new ArrayList<>();

    // Constructeurs
    public SupplierCard() {
    }

    // Getters & Setters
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

    public List<AccountTransaction> getAccountTransactions() {
        return accountTransactions;
    }

    public void setAccountTransactions(List<AccountTransaction> accountTransactions) {
        this.accountTransactions = accountTransactions;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public List<Payment> getPayments() {
        return payments;
    }

    public void setPayments(List<Payment> payments) {
        this.payments = payments;
    }

    // Helper methods
    public void addPayment(Payment payment) {
        payments.add(payment);
        payment.setSupplierCard(this);
    }

    public void removePayment(Payment payment) {
        payments.remove(payment);
        payment.setSupplierCard(null);
    }
}