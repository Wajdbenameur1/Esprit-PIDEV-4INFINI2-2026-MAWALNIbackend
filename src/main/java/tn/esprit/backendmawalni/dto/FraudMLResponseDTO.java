package tn.esprit.backendmawalni.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class FraudMLResponseDTO {

    @JsonProperty("fraud_probability")
    private double fraudProbability;

    @JsonProperty("fraud_score")
    private int fraudScore;

    @JsonProperty("label")
    private String label;
}