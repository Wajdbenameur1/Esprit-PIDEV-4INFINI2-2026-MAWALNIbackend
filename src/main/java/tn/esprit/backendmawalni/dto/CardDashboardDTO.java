package tn.esprit.backendmawalni.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class CardDashboardDTO {

    // Infos carte
    private String cardNumber;          // masqué ex: "•••• •••• •••• 4521"
    private BigDecimal balance;
    private String cardStatus;
    private LocalDate expirationDate;

    // Trust Score
    private Integer trustScore;         // 0–100
    private String trustLevel;          // "Excellent" | "Bon" | "Moyen" | "Faible"
    private String trustBadge;          // "green" | "blue" | "orange" | "red"

    // Cashback
    private BigDecimal totalCashbackEarned;
    private BigDecimal cashbackThisMonth;
    private Double currentCashbackRate; // ex: 2.2 pour 2.2%
    private BigDecimal nextCashbackEstimate;

    // Alerte solde
    private Boolean balanceBelowAlert;
    private BigDecimal minimumBalanceAlert;
}