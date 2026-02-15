package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
public class AccountTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long transactionId;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private TransactionType transactionType;

    private LocalDateTime transactionDate;

    private String description;

    // Many transactions belong to one SupplierCard
    @ManyToOne
    @JoinColumn(name = "supplier_card_id")
    private SupplierCard supplierCard;

    // One transaction has one TransactionRiskAssessment
    @OneToOne(mappedBy = "transaction", cascade = CascadeType.ALL)
    private TransactionRiskAssessment transactionRiskAssessment;
}
