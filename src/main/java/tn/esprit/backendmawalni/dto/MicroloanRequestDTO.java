// ── Add these fields to your existing MicroloanRequestDTO.java ───────────────
package tn.esprit.backendmawalni.dto;

import lombok.*;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import tn.esprit.backendmawalni.entities.enums.RepaymentMethod;

import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class MicroloanRequestDTO {

    private Double    amount;
    private Double    interestRate;
    private LocalDate requestDate;
    private LoanStatus status;
    private Long      userId;
    private Long      projectId;
    private Long      insuranceId;
    private Integer   durationMonths;    // repayment duration in months
    private RepaymentMethod repaymentMethod;   // CONSTANT_ANNUITY, CONSTANT_PRINCIPAL, etc.
}