package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FraudAlertDTO {
    private Long transactionId;
    private BigDecimal amount;
    private int fraudScore;
    private String label;
    private List<String> triggeredRules;
    private LocalDateTime detectedAt;
    private Long cardId;
}