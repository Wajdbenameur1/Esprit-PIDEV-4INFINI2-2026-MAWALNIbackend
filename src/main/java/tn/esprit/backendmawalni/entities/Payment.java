package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    @NotBlank(message = "Le montant est obligatoire")
    @Pattern(
            regexp = "^\\d+(\\.\\d{1,2})?$",
            message = "Le montant doit être un nombre valide (ex: 1500.00)"
    )
    private String amount;

    @Size(max = 10, message = "L'identifiant de transaction ne peut pas dépasser 10 caractères")
    private String transactionId;

    @Size(max = 10, message = "La devise ne peut pas dépasser 10 caractères")
    private String currency;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private LocalDateTime createdAt;

    @Pattern(
            regexp = "^(\\d+(\\.\\d{1,2})?)?$",
            message = "La taxe doit être un nombre valide (ex: 15.00)"
    )
    private String tax;

    @Pattern(
            regexp = "^(\\d+(\\.\\d{1,2})?)?$",
            message = "Les frais fournisseur doivent être un nombre valide (ex: 25.00)"
    )
    private String feeProvider;

    @NotNull(message = "La commande est obligatoire")
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "command_id", unique = true)
    @JsonIgnoreProperties({"user", "service", "hibernateLazyInitializer", "handler"})
    private Command command;

    // SupplierCard est optionnelle — les commandes marketplace n'ont pas forcément de carte
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_card_id", nullable = true)
    @JsonIgnoreProperties({"cardAccount", "accountTransactions", "payments", "user",
            "hibernateLazyInitializer", "handler"})
    private SupplierCard supplierCard;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (status == null)    status    = PaymentStatus.PENDING;
        if (currency == null || currency.isBlank()) currency = "TND";
    }
}