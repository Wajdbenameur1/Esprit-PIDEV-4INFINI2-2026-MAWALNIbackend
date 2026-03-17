package tn.esprit.backendmawalni.dto;

import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.InsuranceStatus;

import java.time.LocalDate;

@Data
public class InsuranceRequestDTO {
    private String type;
    private Double coverageAmount;
    private Double premium;
    private LocalDate startDate;
    private LocalDate endDate;
    private InsuranceStatus status;
    private Long microloanId;
    private Long userId;
}