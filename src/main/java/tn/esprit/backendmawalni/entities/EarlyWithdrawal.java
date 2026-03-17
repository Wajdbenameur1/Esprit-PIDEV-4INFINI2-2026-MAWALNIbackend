package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor

public class EarlyWithdrawal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long withdrawalId;

    private LocalDateTime withdrawalDate;

    private Double refundedAmount;

    private Double appliedInterestRate;

    // One EarlyWithdrawal -> One BlockedAccount
    @OneToOne

    private BlockedAccount blockedAccount;
}
