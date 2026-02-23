package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import java.util.List;


import java.time.LocalDate;
import java.util.List;
@Setter
@Getter
@Entity
@Data
public class Microloan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long loanId;
    @NotNull(message = "Le montant du microcrédit est obligatoire")
    @Positive(message = "Le montant du microcrédit doit être positif")
    private Double amount;
    @NotNull(message = "Le taux d'intérêt est obligatoire")
    @DecimalMin(value = "0.0", inclusive = false, message = "Le taux d'intérêt doit être positif")
    private Double interestRate;
    @NotNull(message = "La date de demande est obligatoire")
    @PastOrPresent(message = "La date de demande ne peut pas être dans le futur")
    private LocalDate requestDate;
    @NotNull(message = "Le statut du microcrédit est obligatoire")
    @Enumerated(EnumType.STRING)
    private LoanStatus status;

    @ManyToOne
    @JoinColumn(name = "user_id")

    private User user;

    @OneToMany(mappedBy = "loan")
    private List<Repayment> repayments;
    @ManyToOne
    private Project project;
    @OneToOne
    @JoinColumn(name = "insurance_id")
    private Insurance insurance;
    @AssertTrue(message = "Le montant doit être supérieur à zéro et le taux doit être positif")
    private boolean isAmountAndInterestValid() {
        if (amount == null || interestRate == null) return true; // @NotNull gère déjà
        return amount > 0 && interestRate > 0;
    }
    @AssertTrue(message = "L'assurance doit être active pour être liée à un microcrédit")
    private boolean isInsuranceActive() {
        if (insurance == null) return true; // pas obligatoire
        return insurance.getStatus() != null && insurance.getStatus().name().equals("ACTIVE");
    }

}

