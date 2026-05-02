package tn.esprit.backendmawalni.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class DashboardStatsDTO {

    // ── KPI Cards ──────────────────────────────────────────────────────────────
    private long totalUsers;
    private long activeUsers;
    private long totalMicroloans;
    private double totalLoanAmount;
    private long activeInsurances;
    private double totalPremiumRevenue;
    private long totalProjects;
    private long pendingProjects;
    private long totalBlogs;
    private long totalComplaints;

    // ── Users by role ──────────────────────────────────────────────────────────
    private Map<String, Long> usersByRole;

    // ── Users by status ────────────────────────────────────────────────────────
    private Map<String, Long> usersByStatus;

    // ── Microloans by status ───────────────────────────────────────────────────
    private Map<String, Long> loansByStatus;

    // ── Microloans by repayment method ─────────────────────────────────────────
    private Map<String, Long> loansByMethod;

    // ── Insurance by type ──────────────────────────────────────────────────────
    private Map<String, Long> insuranceByType;

    // ── Insurance by status ────────────────────────────────────────────────────
    private Map<String, Long> insuranceByStatus;

    // ── Projects by status ─────────────────────────────────────────────────────
    private Map<String, Long> projectsByStatus;

    // ── Loans per month (last 12 months) ───────────────────────────────────────
    private List<String> loanMonthLabels;
    private List<Long>   loanCountPerMonth;
    private List<Double> loanAmountPerMonth;

    // ── Credit score distribution ──────────────────────────────────────────────
    private Map<String, Long> creditScoreDistribution;

    // ── Average credit score ───────────────────────────────────────────────────
    private double avgCreditScore;

    // ── Complaints by status ───────────────────────────────────────────────────
    private Map<String, Long> complaintsByStatus;

    // ── Top 5 loan amounts ─────────────────────────────────────────────────────
    private List<Double> topLoanAmounts;

    // ── Revenue & Expenses ─────────────────────────────────────────────────────
    private double totalRevenue;
    private double totalExpenses;
    private double netCashFlow;
    private Map<String, Double> revenueBySource;
    private Map<String, Double> expensesByCategory;
    private List<Double> revenuePerMonth;
    private List<Double> expensesPerMonth;

    // ── Financial Insights ─────────────────────────────────────────────────────
    private long totalInsights;
    private Map<String, Long>   insightsByTopic;
    private Map<String, Long>   insightsByIndicator;
    private Map<String, Double> avgValueByTopic;

    // ── Financial Snapshots ────────────────────────────────────────────────────
    private double avgCashFlowSnapshot;
    private double avgDebtRatio;
}
