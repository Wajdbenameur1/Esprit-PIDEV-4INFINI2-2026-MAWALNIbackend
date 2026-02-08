package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.CardStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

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
    @OneToOne
    @JoinColumn(name = "account_id")
    private CardAccount account;
    @ManyToOne
    private User user;
}

