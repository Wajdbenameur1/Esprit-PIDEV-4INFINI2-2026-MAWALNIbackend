package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.DashboardStatsDTO;
import tn.esprit.backendmawalni.entities.*;
import tn.esprit.backendmawalni.entities.enums.*;
import tn.esprit.backendmawalni.repository.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardStatsService {

    private final UserRepository         userRepo;
    private final MicroloanRepository    loanRepo;
    private final InsuranceRepository    insuranceRepo;
    private final ProjectRepository      projectRepo;
    private final CreditScoreRepository  creditScoreRepo;
    private final BlogRepository         blogRepo;
    private final ComplaintRepository    complaintRepo;
    private final RevenueRepository      revenueRepo;
    private final ExpensesRepository     expensesRepo;
    private final FinancialInsightRepository insightRepo;
    private final FinancialSnapshotRepository snapshotRepo;

    public DashboardStatsDTO getStats() {

        // ── Users ──────────────────────────────────────────────────────────────
        List<User> allUsers = userRepo.findAll();
        long totalUsers  = allUsers.size();
        long activeUsers = allUsers.stream()
                .filter(u -> u.getStatus() != null && "ACTIVE".equalsIgnoreCase(u.getStatus().name()))
                .count();

        Map<String, Long> usersByRole = allUsers.stream()
                .filter(u -> u.getRole() != null)
                .collect(Collectors.groupingBy(u -> u.getRole().name(), Collectors.counting()));

        Map<String, Long> usersByStatus = allUsers.stream()
                .filter(u -> u.getStatus() != null)
                .collect(Collectors.groupingBy(u -> u.getStatus().name(), Collectors.counting()));

        // ── Microloans ─────────────────────────────────────────────────────────
        List<Microloan> allLoans = loanRepo.findAll();
        long totalMicroloans = allLoans.size();
        double totalLoanAmount = allLoans.stream()
                .mapToDouble(l -> l.getAmount() != null ? l.getAmount() : 0)
                .sum();

        Map<String, Long> loansByStatus = allLoans.stream()
                .filter(l -> l.getStatus() != null)
                .collect(Collectors.groupingBy(l -> l.getStatus().name(), Collectors.counting()));

        Map<String, Long> loansByMethod = allLoans.stream()
                .filter(l -> l.getRepaymentMethod() != null)
                .collect(Collectors.groupingBy(l -> l.getRepaymentMethod().name(), Collectors.counting()));

        // ── Loans per month (last 12 months) ───────────────────────────────────
        List<String> loanMonthLabels = new ArrayList<>();
        List<Long>   loanCountPerMonth = new ArrayList<>();
        List<Double> loanAmountPerMonth = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
        LocalDate now = LocalDate.now();
        for (int i = 11; i >= 0; i--) {
            LocalDate month = now.minusMonths(i);
            loanMonthLabels.add(month.format(fmt));
            int y = month.getYear(), m = month.getMonthValue();
            List<Microloan> monthLoans = allLoans.stream()
                    .filter(l -> l.getRequestDate() != null
                            && l.getRequestDate().getYear() == y
                            && l.getRequestDate().getMonthValue() == m)
                    .collect(Collectors.toList());
            loanCountPerMonth.add((long) monthLoans.size());
            loanAmountPerMonth.add(monthLoans.stream()
                    .mapToDouble(l -> l.getAmount() != null ? l.getAmount() : 0).sum());
        }

        // ── Insurance ──────────────────────────────────────────────────────────
        List<Insurance> allInsurances = insuranceRepo.findAll();
        long activeInsurances = allInsurances.stream()
                .filter(i -> i.getStatus() != null && InsuranceStatus.ACTIVE == i.getStatus())
                .count();
        double totalPremiumRevenue = allInsurances.stream()
                .mapToDouble(i -> i.getPremium() != null ? i.getPremium() : 0).sum();

        Map<String, Long> insuranceByType = allInsurances.stream()
                .filter(i -> i.getType() != null)
                .collect(Collectors.groupingBy(Insurance::getType, Collectors.counting()));

        Map<String, Long> insuranceByStatus = allInsurances.stream()
                .filter(i -> i.getStatus() != null)
                .collect(Collectors.groupingBy(i -> i.getStatus().name(), Collectors.counting()));

        // ── Projects ───────────────────────────────────────────────────────────
        List<Project> allProjects = projectRepo.findAll();
        long totalProjects  = allProjects.size();
        long pendingProjects = allProjects.stream()
                .filter(p -> p.getStatus() != null && "PENDING".equalsIgnoreCase(p.getStatus()))
                .count();

        Map<String, Long> projectsByStatus = allProjects.stream()
                .filter(p -> p.getStatus() != null)
                .collect(Collectors.groupingBy(Project::getStatus, Collectors.counting()));

        // ── Credit scores ──────────────────────────────────────────────────────
        List<CreditScore> scores = creditScoreRepo.findAll();
        double avgCreditScore = scores.stream()
                .mapToDouble(CreditScore::getScoreValue).average().orElse(0);

        Map<String, Long> creditScoreDistribution = new LinkedHashMap<>();
        creditScoreDistribution.put("300-449", scores.stream().filter(s -> s.getScoreValue() < 450).count());
        creditScoreDistribution.put("450-549", scores.stream().filter(s -> s.getScoreValue() >= 450 && s.getScoreValue() < 550).count());
        creditScoreDistribution.put("550-649", scores.stream().filter(s -> s.getScoreValue() >= 550 && s.getScoreValue() < 650).count());
        creditScoreDistribution.put("650-749", scores.stream().filter(s -> s.getScoreValue() >= 650 && s.getScoreValue() < 750).count());
        creditScoreDistribution.put("750-850", scores.stream().filter(s -> s.getScoreValue() >= 750).count());

        // ── Blogs & Complaints ─────────────────────────────────────────────────
        long totalBlogs      = blogRepo.count();
        long totalComplaints = complaintRepo.count();

        Map<String, Long> complaintsByStatus = complaintRepo.findAll().stream()
                .filter(c -> c.getStatus() != null)
                .collect(Collectors.groupingBy(c -> c.getStatus().name(), Collectors.counting()));

        // ── Top 5 loan amounts ─────────────────────────────────────────────────
        List<Double> topLoanAmounts = allLoans.stream()
                .map(Microloan::getAmount)
                .filter(Objects::nonNull)
                .sorted(Comparator.reverseOrder())
                .limit(5)
                .collect(Collectors.toList());

        // ── Revenue & Expenses ─────────────────────────────────────────────────
        List<Revenue> allRevenues  = revenueRepo.findAll();
        List<Expenses> allExpenses = expensesRepo.findAll();

        double totalRevenue  = allRevenues.stream().mapToDouble(r -> r.getAmount() != null ? r.getAmount() : 0).sum();
        double totalExpenses = allExpenses.stream().mapToDouble(e -> e.getAmount() != null ? e.getAmount() : 0).sum();
        double netCashFlow   = totalRevenue - totalExpenses;

        Map<String, Double> revenueBySource = allRevenues.stream()
                .filter(r -> r.getSource() != null)
                .collect(Collectors.groupingBy(Revenue::getSource,
                        Collectors.summingDouble(r -> r.getAmount() != null ? r.getAmount() : 0)));

        Map<String, Double> expensesByCategory = allExpenses.stream()
                .filter(e -> e.getCategory() != null)
                .collect(Collectors.groupingBy(Expenses::getCategory,
                        Collectors.summingDouble(e -> e.getAmount() != null ? e.getAmount() : 0)));

        // Revenue & Expenses per month (last 12)
        List<Double> revenuePerMonth  = new ArrayList<>();
        List<Double> expensesPerMonth = new ArrayList<>();
        for (int i = 11; i >= 0; i--) {
            LocalDate month = now.minusMonths(i);
            int y = month.getYear(), m = month.getMonthValue();
            revenuePerMonth.add(allRevenues.stream()
                    .filter(r -> r.getDate() != null && r.getDate().getYear() == y && r.getDate().getMonthValue() == m)
                    .mapToDouble(r -> r.getAmount() != null ? r.getAmount() : 0).sum());
            expensesPerMonth.add(allExpenses.stream()
                    .filter(e -> e.getDate() != null && e.getDate().getYear() == y && e.getDate().getMonthValue() == m)
                    .mapToDouble(e -> e.getAmount() != null ? e.getAmount() : 0).sum());
        }

        // ── Financial Insights ─────────────────────────────────────────────────
        List<FinancialInsight> allInsights = insightRepo.findAll();
        Map<String, Long> insightsByTopic = allInsights.stream()
                .filter(i -> i.getRelatedTopic() != null)
                .collect(Collectors.groupingBy(i -> i.getRelatedTopic().name(), Collectors.counting()));
        Map<String, Long> insightsByIndicator = allInsights.stream()
                .filter(i -> i.getIndicatorType() != null)
                .collect(Collectors.groupingBy(i -> i.getIndicatorType().name(), Collectors.counting()));
        Map<String, Double> avgValueByTopic = allInsights.stream()
                .filter(i -> i.getRelatedTopic() != null && i.getValue() != null)
                .collect(Collectors.groupingBy(i -> i.getRelatedTopic().name(),
                        Collectors.averagingDouble(FinancialInsight::getValue)));

        // ── Financial Snapshots ────────────────────────────────────────────────
        List<FinancialSnapshot> allSnapshots = snapshotRepo.findAll();
        double avgCashFlowSnapshot = allSnapshots.stream()
                .filter(s -> s.getCashFlow() != null).mapToDouble(FinancialSnapshot::getCashFlow).average().orElse(0);
        double avgDebtRatio = allSnapshots.stream()
                .filter(s -> s.getDebtRatio() != null).mapToDouble(FinancialSnapshot::getDebtRatio).average().orElse(0);

        return DashboardStatsDTO.builder()
                .totalUsers(totalUsers)
                .activeUsers(activeUsers)
                .totalMicroloans(totalMicroloans)
                .totalLoanAmount(Math.round(totalLoanAmount * 100.0) / 100.0)
                .activeInsurances(activeInsurances)
                .totalPremiumRevenue(Math.round(totalPremiumRevenue * 100.0) / 100.0)
                .totalProjects(totalProjects)
                .pendingProjects(pendingProjects)
                .totalBlogs(totalBlogs)
                .totalComplaints(totalComplaints)
                .usersByRole(usersByRole)
                .usersByStatus(usersByStatus)
                .loansByStatus(loansByStatus)
                .loansByMethod(loansByMethod)
                .insuranceByType(insuranceByType)
                .insuranceByStatus(insuranceByStatus)
                .projectsByStatus(projectsByStatus)
                .loanMonthLabels(loanMonthLabels)
                .loanCountPerMonth(loanCountPerMonth)
                .loanAmountPerMonth(loanAmountPerMonth)
                .creditScoreDistribution(creditScoreDistribution)
                .avgCreditScore(Math.round(avgCreditScore * 10.0) / 10.0)
                .complaintsByStatus(complaintsByStatus)
                .topLoanAmounts(topLoanAmounts)
                .totalRevenue(Math.round(totalRevenue * 100.0) / 100.0)
                .totalExpenses(Math.round(totalExpenses * 100.0) / 100.0)
                .netCashFlow(Math.round(netCashFlow * 100.0) / 100.0)
                .revenueBySource(revenueBySource)
                .expensesByCategory(expensesByCategory)
                .revenuePerMonth(revenuePerMonth)
                .expensesPerMonth(expensesPerMonth)
                .insightsByTopic(insightsByTopic)
                .insightsByIndicator(insightsByIndicator)
                .avgValueByTopic(avgValueByTopic)
                .totalInsights((long) allInsights.size())
                .avgCashFlowSnapshot(Math.round(avgCashFlowSnapshot * 100.0) / 100.0)
                .avgDebtRatio(Math.round(avgDebtRatio * 10000.0) / 100.0)
                .build();
    }
}
