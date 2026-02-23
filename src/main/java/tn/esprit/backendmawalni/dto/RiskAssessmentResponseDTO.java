package tn.esprit.backendmawalni.dto;

import lombok.Getter;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;
import java.time.LocalDate;

@Getter
@Setter
public class RiskAssessmentResponseDTO {

    private Long assessmentId;
    private Double cashFlow;
    private Double debtRatio;
    private Double salary;
    private Integer creditScore;
    private Double sectorRisk;
    private Double locationRisk;
    private Double riskScore;
    private RiskLevel riskLevel;
    private String recommendation;
    private LocalDate assessmentDate;
    private Long projectId;
    private Long userId;

}
