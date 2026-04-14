package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountProductType;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.entities.enums.InterestCalculationMode;

import java.time.LocalDateTime;
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BlockedAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long blockedAccountId;

    private Double amount;

    private Integer durationMonths;

    private Double interestRate;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    @Column(unique = true, nullable = false, length = 20)
    private String rib;

    @Enumerated(EnumType.STRING)
    private BlockedAccountStatus status;

    @Enumerated(EnumType.STRING)
    private BlockedAccountProductType productType;

    @Enumerated(EnumType.STRING)
    private InterestCalculationMode interestCalculationMode;

    private Double baseTmm;
    private Double penaltyRate;
    private Integer elapsedYearsAtWithdrawal;
    private Double refundedAmount;

    // Many BlockedAccounts -> One User
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
}
