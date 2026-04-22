package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BlockedAccountResponseDTO {
    private Long blockedAccountId;
    private Double amount;
    private Double finalAmount;
    private Integer durationMonths;
    private Double interestRate;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String rib;
    private BlockedAccountStatus status;
    private Long userId;
    private String clientName;
    private String clientEmail;
    private String productType;
    private String interestCalculationMode;
    private Double baseTmm;
    private Double penaltyRate;
    private Double refundedAmount;
    private Integer elapsedYears;

    private String accountDisplayType;
    private Boolean maturityReached;

    private List<YearDetail> yearlyDetails;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class YearDetail {
        private Integer yearNumber;
        private Double amountBeforeYear;
        private Double appliedRate;
        private Double factorPower;
        private Double amountAfterYear;
    }
}