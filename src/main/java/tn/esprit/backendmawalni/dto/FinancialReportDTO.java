package tn.esprit.backendmawalni.dto;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
public class FinancialReportDTO {

    // ── Contexte ──────────────────────────────────────────────────────────
    private Long      snapshotId;
    private LocalDate snapshotDate;
    private Long      projectId;
    private String    projectName;
    private String    packName;
    private Integer   periodMonths;

    // ── Données brutes ────────────────────────────────────────────────────
    private Double totalRevenue;
    private Double totalExpenses;
    private Double monthlyRevenue;
    private Double monthlyExpenses;

    // ── Champs FinancialSnapshot (sauvegardés) ────────────────────────────
    private Double cashFlow;      // totalRevenue − totalExpenses
    private Double debtRatio;     // (mensualité / rev_mensuel) × 100

    // ── KPIs dérivés ──────────────────────────────────────────────────────
    private Double  coverageRatio;              // rev_mensuel / mensualité
    private Double  savingsRate;                // cashFlow / totalRevenue × 100
    private Double  expenseRatio;               // totalExpenses / totalRevenue × 100
    private Double  burnRate;                   // totalExpenses / periodMonths
    private Double  runway;                     // cashFlow / burnRate (mois)
    private Double  remainingRepaymentCapacity; // 33%×revMensuel − mensualité
    private Double  guarantorEffortRate;        // mensualité / salaire_garant × 100
    private Double  estimatedRemainingBalance;  // capital restant dû estimé
    private Integer healthScore;                // 0–100 (100 = parfait)

    // ── Récurrence ────────────────────────────────────────────────────────
    private Double recurringExpenseRatio;   // % dépenses récurrentes
    private Double recurringRevenueRatio;   // % revenus récurrents
    private Double recurringExpenseAmount;
    private Double recurringRevenueAmount;

    // ── Données crédit (lues depuis project.dynamicFields) ────────────────
    private Double  creditMonthlyPayment;
    private Double  creditAmount;
    private Integer creditDurationMonths;
    private Double  guarantorSalary;
    private Double  annualRate;
    private Double  totalCreditCost;    // mensualité × durée
    private Double  totalInterest;      // totalCreditCost − creditAmount

    // ── Répartitions ──────────────────────────────────────────────────────
    private Map<String, Double> expensesByCategory;
    private Map<String, Double> revenuesBySource;

    // ── Séries temporelles ────────────────────────────────────────────────
    private List<MonthPoint> monthlyEvolution;    // historique réel
    private List<MonthPoint> cashFlowProjection;  // prévision 12 mois
    private List<AmortRow>   amortizationTable;   // tableau d'amortissement

    // ── Alertes & recommandations ─────────────────────────────────────────
    private List<Alert>  alerts;
    private List<String> recommendations;
    private Long   loanId;           // e.g. 1  → links to /api/microloans/1/plan
    private String loanStatus;       // "DISBURSED" | "APPROVED"
    private String repaymentMethod;

    // ════════════════════════════════════════════════════════════════════
    @Data
    public static class MonthPoint {
        private String month;
        private Double revenue;
        private Double expenses;
        private Double cashFlow;
    }

    @Data
    public static class AmortRow {
        private Integer month;
        private Double  monthlyPayment;
        private Double  capital;
        private Double  interest;
        private Double  remainingBalance;
    }

    @Data
    public static class Alert {
        private String level;    // CRITICAL / WARNING / INFO
        private String title;
        private String message;
    }
}