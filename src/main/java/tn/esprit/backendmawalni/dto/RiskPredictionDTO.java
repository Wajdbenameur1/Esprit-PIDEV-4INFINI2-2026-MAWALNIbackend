package tn.esprit.backendmawalni.dto;

// ====================================================================
//  LOCALISATION :
//  src/main/java/tn/esprit/backendmawalni/dto/RiskPredictionDTO.java
//
//  Ce DTO reçoit la réponse JSON de la FastAPI DSO1
//  et est renvoyé tel quel à Angular via le controller.
// ====================================================================

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiskPredictionDTO {

    /** "LOW" | "MEDIUM" | "HIGH" */
    @JsonProperty("risk_level")
    private String riskLevel;

    /** Score LDA normalisé de 0 à 100 */
    @JsonProperty("computed_risk_score")
    private double computedRiskScore;

    /** Probabilité que le projet soit HIGH risk (0–1) */
    @JsonProperty("probability_high")
    private double probabilityHigh;

    /** Probabilité LOW ou MEDIUM (0–1) */
    @JsonProperty("probability_low_med")
    private double probabilityLowMed;

    /** true si le modèle classifie HIGH risk */
    @JsonProperty("is_high_risk")
    private boolean isHighRisk;
}