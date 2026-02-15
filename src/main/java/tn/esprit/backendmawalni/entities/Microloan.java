package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import java.util.List;


import java.time.LocalDate;
import java.util.List;
@Setter
@Getter
@Entity
@Data
public class Microloan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long loanId;

    private Double amount;
    private Double interestRate;
    private LocalDate requestDate;

    @Enumerated(EnumType.STRING)
    private LoanStatus status;

    @ManyToOne
    @JoinColumn(name = "user_id")

    private User user;

    @OneToMany(mappedBy = "loan")
    private List<Repayment> repayments;
    @ManyToOne
    private Project project;
    @OneToOne
    @JoinColumn(name = "insurance_id")
    private Insurance insurance;

}

