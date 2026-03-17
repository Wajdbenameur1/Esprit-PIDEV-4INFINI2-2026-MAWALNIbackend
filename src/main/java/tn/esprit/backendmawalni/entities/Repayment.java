package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Repayment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long repaymentId;

    private Float amount;

    private LocalDate repaymentDate;

    private String status;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    // ✅ IMPORTANT : Cette propriété "loan" doit exister pour le mappedBy
    @ManyToOne
    @JoinColumn(name = "loan_loan_id")
    private Microloan loan;
}