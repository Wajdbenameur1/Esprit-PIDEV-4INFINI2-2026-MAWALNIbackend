// tn.esprit.backendmawalni.dto/SaveRepaymentPlanDTO.java
package tn.esprit.backendmawalni.dto;

import lombok.Data;
import java.util.List;

/**
 * Payload sent by Angular when the client confirms their repayment plan.
 * Contains the full pre-computed amortisation schedule.
 */
@Data
public class SaveRepaymentPlanDTO {

    /** Each row of the amortisation schedule */
    private List<RowDTO> rows;

    @Data
    public static class RowDTO {
        private Integer month;
        private Double  principal;
        private Double  interest;
        private Double  total;
        private Double  balance;
        private Double  insurancePremium;
    }
}