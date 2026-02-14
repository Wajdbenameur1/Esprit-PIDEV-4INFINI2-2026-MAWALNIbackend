package tn.esprit.backendmawalni.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class RepaymentResponseDTO {
    private Long repaymentId;
    private Double amount;
    private LocalDate repaymentDate;
    private String status;
    private Long loanId;
    private Long userId;
}