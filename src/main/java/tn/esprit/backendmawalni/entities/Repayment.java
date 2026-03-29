package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Repayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long repaymentId;

    private Float     amount;
    private LocalDate repaymentDate;
    private String    status;           // COMPLETED | PENDING_VERIFICATION | FAILED

    // ── New fields ─────────────────────────────────────────────────────────
    private String  paymentMethod;      // CARD | BANK_TRANSFER
    private String  transferReference;  // bank transfer reference number
    private String  bankName;           // client's bank name
    private Integer instalmentMonth;    // which month of the schedule (1..n)

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "loan_loan_id")
    private Microloan loan;
}