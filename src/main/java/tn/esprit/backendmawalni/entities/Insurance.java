package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.InsuranceStatus;

import java.time.LocalDate;
@Setter
@Getter
@Entity
@Data

public class Insurance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long insuranceId;
    @NotBlank(message = "Le type d'assurance est obligatoire")
    @Column(nullable = false)
    private String type;
    @NotNull(message = "Le montant de couverture est obligatoire")
    @Positive(message = "Le montant de couverture doit être positif")
    @Column(nullable = false)
    private Double coverageAmount;
    @NotNull(message = "La prime est obligatoire")
    @Positive(message = "La prime doit être positive")
    @Column(nullable = false)
    private Double premium;
    @NotNull(message = "La date de début est obligatoire")
    @FutureOrPresent(message = "La date de début doit être aujourd'hui ou dans le futur")
    @Column(nullable = false)
    private LocalDate startDate;
    @NotNull(message = "La date de fin est obligatoire")
    @Future(message = "La date de fin doit être dans le futur")
    @Column(nullable = false)
    private LocalDate endDate;
    @NotNull(message = "Le statut de l'assurance est obligatoire")
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private InsuranceStatus status;

    /** Client requested cancellation before end date */
    @Column(columnDefinition = "boolean default false")
    private boolean cancellationRequested = false;

    /** Client requested renewal at end date */
    @Column(columnDefinition = "boolean default false")
    private boolean renewalRequested = false;

    /** Admin alert sent (7 days before end) */
    @Column(columnDefinition = "boolean default false")
    private boolean expiryAlertSent = false;

    /** Early cancellation penalty amount (calculated at cancellation request time) */
    @Column(columnDefinition = "double default 0")
    private Double cancellationPenalty = 0.0;

    /** Premiums already paid and forfeited upon early cancellation */
    @Column(columnDefinition = "double default 0")
    private Double paidPremiumsLost = 0.0;
    @OneToOne(mappedBy = "insurance")
    private Microloan microloan;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @AssertTrue(message = "La date de fin doit être après la date de début")
    private boolean isEndDateAfterStartDate() {
        if (startDate == null || endDate == null) {
            return true; // laisser passer, @NotNull gère déjà
        }
        return endDate.isAfter(startDate);
    }
}

