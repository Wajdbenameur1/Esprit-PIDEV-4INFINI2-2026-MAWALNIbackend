// tn.esprit.backendmawalni.dto/MicroloanResponseDTO.java
package tn.esprit.backendmawalni.dto;

import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import tn.esprit.backendmawalni.entities.enums.RepaymentMethod;

import java.time.LocalDate;

@Data
public class MicroloanResponseDTO {

    private Long loanId;
    private Double amount;
    private Double interestRate;
    private Integer durationMonths;
    private RepaymentMethod repaymentMethod;
    private LocalDate requestDate;
    private LoanStatus status;

    // User info
    private Long userId;
    private String userName;
    private String userEmail;

    // Related entities
    private Long projectId;
    private String projectName; // ✅ NOUVEAU — nom du projet lié (null si aucun projet)

    private Long insuranceId;
}