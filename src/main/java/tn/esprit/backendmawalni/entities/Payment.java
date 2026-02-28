package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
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

    private String amount;
    private String transactionId;
    private String currency;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private LocalDateTime createdAt;
    private String tax;
    private String feeProvider;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "command_id")
    @JsonIgnoreProperties({"user", "service", "hibernateLazyInitializer", "handler"})
    private Command command;

    // ✅ OBLIGATOIRE : Microloan.java (module collègue) déclare mappedBy = "loan"
    // → le nom du champ doit rester exactement "loan" pour qu'Hibernate resolve la relation
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id")
    @JsonIgnoreProperties({"payments", "user", "hibernateLazyInitializer", "handler"})
    private Microloan loan;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = PaymentStatus.PENDING;
        }
        if (currency == null || currency.isEmpty()) {
            currency = "TND";
        }
    }
}