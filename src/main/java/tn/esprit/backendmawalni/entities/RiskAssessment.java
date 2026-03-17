package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;

import java.time.LocalDate;

@Entity
@Getter
@Setter
public class RiskAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long assessmentId;

    // Valeurs financières : peuvent être null, mais si présentes doivent être positives
    @PositiveOrZero(message = "Cash flow doit être positif")
    private Double cashFlow;

    @PositiveOrZero(message = "Debt ratio doit être positif")
    private Double debtRatio;

    @PositiveOrZero(message = "Salaire doit être positif")
    private Double salary;

    @Min(value = 0, message = "Credit score minimum 0")
    @Max(value = 850, message = "Credit score maximum 850")
    private Integer creditScore;

    @PositiveOrZero(message = "Risque secteur doit être positif")
    private Double sectorRisk;

    @PositiveOrZero(message = "Risque localisation doit être positif")
    private Double locationRisk;

    private Double riskScore;

    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;

    @Size(max = 500, message = "La recommandation ne doit pas dépasser 500 caractères")
    private String recommendation;

    private LocalDate assessmentDate;

    @ManyToOne
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @PrePersist
    protected void onCreate() {
        assessmentDate = LocalDate.now();
    }
}