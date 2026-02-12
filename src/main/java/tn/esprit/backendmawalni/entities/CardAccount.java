package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Data
public class CardAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long accountId;

    private String accountNumber;

    private BigDecimal balance;

    @Enumerated(EnumType.STRING)
    private AccountStatus status;

    private LocalDateTime createdAt;

    // One account belongs to one user
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    // One account can have many supplier cards
    @OneToMany(mappedBy = "cardAccount", cascade = CascadeType.ALL)
    private List<SupplierCard> supplierCards;
}
