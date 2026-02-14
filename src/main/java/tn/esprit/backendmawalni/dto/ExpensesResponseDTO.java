package tn.esprit.backendmawalni.dto;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
public class ExpensesResponseDTO {

    private Long expenseId;
    private String category;
    private Double amount;
    private LocalDate date;
    private Boolean recurring;
    private Long projectId;
    private Long userId;

}
