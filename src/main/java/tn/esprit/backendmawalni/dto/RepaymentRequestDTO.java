package tn.esprit.backendmawalni.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
@Setter
@Getter
@Data
public class RepaymentRequestDTO {
    private Float amount;
    private LocalDate repaymentDate;
    private String status;
    private Long loanId;
    private Long userId;
    private String  paymentMethod;      // CARD | BANK_TRANSFER
    private String  transferReference;  // bank transfer reference number
    private String  bankName;           // client's bank name
    private Integer instalmentMonth;
}
