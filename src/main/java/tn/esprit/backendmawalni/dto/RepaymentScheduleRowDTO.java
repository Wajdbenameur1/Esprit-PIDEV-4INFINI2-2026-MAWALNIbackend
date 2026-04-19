// tn.esprit.backendmawalni.dto/RepaymentScheduleRowDTO.java
package tn.esprit.backendmawalni.dto;

import lombok.Data;

@Data
public class RepaymentScheduleRowDTO {
    private Long   rowId;
    private Integer month;
    private Double  principal;
    private Double  interest;
    private Double  total;
    private Double  balance;
    private Double  penaltyAmount;
    private Double  insurancePremium;
    private Double  cancellationPenaltyCharge;
    private java.time.LocalDate dueDate;
    private boolean overdue;
}