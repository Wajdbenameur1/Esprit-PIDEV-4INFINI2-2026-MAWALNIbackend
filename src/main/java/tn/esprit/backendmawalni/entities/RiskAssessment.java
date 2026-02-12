package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;

import java.time.LocalDate;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiskAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long assessmentId;

    private Double cashFlow;
    private Double debtRatio;
    private Double salary;
    private Integer creditScore;
    private Double sectorRisk;
    private Double locationRisk;
    private Double riskScore;

    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;

    private String recommendation;
    private LocalDate assessmentDate;

    @ManyToOne
    @JoinColumn(name = "project_id")
    private Project project;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
}
