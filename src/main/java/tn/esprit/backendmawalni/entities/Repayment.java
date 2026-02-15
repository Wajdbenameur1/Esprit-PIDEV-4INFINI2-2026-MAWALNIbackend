package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
@Getter
@Setter
@Entity
@Data
public class Repayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long repaymentId;

    private Double amount;
    private LocalDate repaymentDate;
    private String status;
    @ManyToOne
    private Microloan loan;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
}

