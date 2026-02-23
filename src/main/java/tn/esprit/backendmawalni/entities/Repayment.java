package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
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
    @NotNull(message = "Le montant du remboursement est obligatoire")
    @Positive(message = "Le montant du remboursement doit être positif")

    private Double amount;
    @NotNull(message = "La date du remboursement est obligatoire")
    @PastOrPresent(message = "La date du remboursement ne peut pas être dans le futur")
    private LocalDate repaymentDate;
    @NotBlank(message = "Le statut du remboursement est obligatoire")

    private String status;
    @ManyToOne
    private Microloan loan;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
    @AssertTrue(message = "Le montant du remboursement ne peut pas dépasser le solde restant du microcrédit")
    private boolean isAmountValid() {
        if (loan == null || amount == null || loan.getAmount() == null) {
            return true; // @NotNull gère déjà
        }
        // Option simple : le remboursement ne peut pas dépasser le montant du microcrédit
        return amount <= loan.getAmount();
    }
}

