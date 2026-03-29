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
public class EarlyWithdrawalAdminResponseDTO {
    private Long withdrawalId;
    private Long blockedAccountId;
    private Long userId;
    private String clientName;
    private String clientEmail;
    private Double refundedAmount;
    private Double appliedInterestRate;
    private LocalDateTime withdrawalDate;
}