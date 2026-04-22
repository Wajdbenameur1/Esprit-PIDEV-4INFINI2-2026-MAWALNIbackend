// ── Add these fields to your existing Microloan.java entity ─────────────────
package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import tn.esprit.backendmawalni.entities.enums.RepaymentMethod;

import java.time.LocalDate;

@Setter @Getter @Entity @Data
public class Microloan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long loanId;

    @NotNull @Positive
    private Double amount;

    @DecimalMin(value = "0.0", inclusive = false)
    private Double interestRate;

    @NotNull @PastOrPresent
    private LocalDate requestDate;

    @NotNull @Enumerated(EnumType.STRING)
    private LoanStatus status;

    // ← NEW FIELDS
    private Integer durationMonths;    // number of months for repayment
    @Enumerated(EnumType.STRING)
    private RepaymentMethod repaymentMethod;   // CONSTANT_ANNUITY / CONSTANT_PRINCIPAL / IN_FINE / DEFERRED / EARLY_REPAYMENT

    @ManyToOne @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    private Project project;

    @OneToOne @JoinColumn(name = "insurance_id")
    private Insurance insurance;

    @AssertTrue(message = "Amount must be > 0 and interest rate must be positive")
    private boolean isAmountAndInterestValid() {
        if (amount == null || interestRate == null) return true;
        return amount > 0 && interestRate > 0;
    }

    @AssertTrue(message = "Insurance must be ACTIVE to be linked to a microloan")
    private boolean isInsuranceActive() {
        if (insurance == null) return true;
        return insurance.getStatus() != null && insurance.getStatus().name().equals("ACTIVE");
    }
}