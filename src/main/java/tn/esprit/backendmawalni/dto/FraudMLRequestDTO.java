package tn.esprit.backendmawalni.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FraudMLRequestDTO {

    @JsonProperty("amount")
    private double amount;

    @JsonProperty("txn_hour")
    private int txnHour;

    @JsonProperty("txn_day")
    private int txnDay;

    @JsonProperty("card_status")
    private String cardStatus;

    @JsonProperty("avg_amount")
    private double avgAmount;

    @JsonProperty("is_high_risk")
    private int isHighRisk;

    @JsonProperty("risk_score")
    private double riskScore;
}