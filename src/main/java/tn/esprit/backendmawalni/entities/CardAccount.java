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

    @OneToMany(mappedBy = "account")
    private List<AccountTransaction> transactions;
    @OneToOne(mappedBy = "account", cascade = CascadeType.ALL)
    private SupplierCard supplierCard;
}

