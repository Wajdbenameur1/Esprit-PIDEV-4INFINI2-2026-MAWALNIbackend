package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionRiskAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long assessmentId;

    private Double riskScore;

    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;

    private LocalDateTime evaluationDate;

    private String reason;

    @OneToOne
    @JoinColumn(name = "transaction_id", nullable = false)
    private AccountTransaction transaction;
}
