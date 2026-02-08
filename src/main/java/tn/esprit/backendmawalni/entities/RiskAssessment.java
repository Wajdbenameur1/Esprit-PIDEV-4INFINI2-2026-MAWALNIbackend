package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;

import java.time.LocalDateTime;

@Entity
@Data
public class RiskAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long assessmentId;

    private LocalDateTime assessmentDate;
    private String riskDescription;
    private String address;
    private String recommendation;

    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;
    @ManyToOne
    private Project project;
}

