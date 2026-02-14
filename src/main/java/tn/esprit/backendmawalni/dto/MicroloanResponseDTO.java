package tn.esprit.backendmawalni.dto;

import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;

import java.time.LocalDate;

@Data
public class MicroloanResponseDTO {
    private Long loanId;
    private Double amount;
    private Double interestRate;
    private LocalDate requestDate;
    private LoanStatus status;
    private Long userId;
    private Long projectId;
    private Long insuranceId;
}