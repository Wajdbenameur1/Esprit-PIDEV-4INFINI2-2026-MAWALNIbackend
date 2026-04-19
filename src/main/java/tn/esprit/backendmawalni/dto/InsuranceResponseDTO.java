package tn.esprit.backendmawalni.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.InsuranceStatus;

import java.time.LocalDate;

@Data
public class InsuranceResponseDTO {
    private Long insuranceId;
    private String type;
    private Double coverageAmount;
    private Double premium;
    private LocalDate startDate;
    private LocalDate endDate;
    private InsuranceStatus status;
    private Long microloanId;
    private Long userId;
    private boolean cancellationRequested;
    private boolean renewalRequested;
    private boolean expiryAlertSent;
    private Double  cancellationPenalty;
    private Double  paidPremiumsLost;
    private String  loanEndDate;   // ISO date of linked loan end (null if no loan)
}