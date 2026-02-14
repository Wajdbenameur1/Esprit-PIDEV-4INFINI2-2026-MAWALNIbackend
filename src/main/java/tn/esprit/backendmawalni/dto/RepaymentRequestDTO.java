package tn.esprit.backendmawalni.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
@Setter
@Getter
@Data
public class RepaymentRequestDTO {
    private Double amount;
    private LocalDate repaymentDate;
    private String status;
    private Long loanId;
    private Long userId;
}