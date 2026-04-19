package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudScoreDTO {
    private Long transactionId;
    private BigDecimal amount;
    private int fraudScore;
    private String fraudLabel;
    private List<String> triggeredRules;
    private LocalDateTime transactionDate;
    private String cardStatus;
    private Long cardId;
}