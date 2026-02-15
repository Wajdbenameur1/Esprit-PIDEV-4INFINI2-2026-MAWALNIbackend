package tn.esprit.backendmawalni.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;

import java.time.LocalDate;
@Setter
@Getter
@Data
public class MicroloanRequestDTO {
    private Double amount;
    private Double interestRate;
    private LocalDate requestDate;
    private LoanStatus status;
    private Long userId;
    private Long projectId;
    private Long insuranceId;
}