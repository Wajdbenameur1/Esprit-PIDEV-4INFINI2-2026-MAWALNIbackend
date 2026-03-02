package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentDTO {

    private Long paymentId;
    private String amount;
    private String currency;
    private String paymentMethod;
    private String transactionId;
    private String feeProvider;
    private String tax;
    private String status;
    private LocalDateTime createdAt;
    private Long commandId;
}