package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EarlyWithdrawalResponseDTO {
    private Long earlyWithdrawalId;
    private Double refundedAmount;
    private Double appliedInterestRate;
    private LocalDateTime withdrawalDate;
    private Long blockedAccountId;
}
