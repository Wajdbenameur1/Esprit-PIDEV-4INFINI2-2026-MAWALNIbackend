package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.CardStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Entity
@Data
public class SupplierCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long cardId;

    private String cardNumber;

    private BigDecimal balance;

    @Enumerated(EnumType.STRING)
    private CardStatus status;

    private LocalDate issueDate;

    private LocalDate expirationDate;

    // Many cards belong to one CardAccount
    @ManyToOne
    @JoinColumn(name = "account_id")
    private CardAccount cardAccount;

    // If needed: card owner
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    // One card has many transactions
    @OneToMany(mappedBy = "supplierCard", cascade = CascadeType.ALL)
    private List<AccountTransaction> transactions;
}
