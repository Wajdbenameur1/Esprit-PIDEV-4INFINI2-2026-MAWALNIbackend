package tn.esprit.backendmawalni.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tn.esprit.backendmawalni.dto.CreditScoringRequestDTO;
import tn.esprit.backendmawalni.dto.CreditScoringResponseDTO;
import tn.esprit.backendmawalni.entities.*;
import tn.esprit.backendmawalni.entities.enums.HousingStatus;
import tn.esprit.backendmawalni.entities.enums.MaritalStatus;
import tn.esprit.backendmawalni.entities.enums.VerificationStatus;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.repository.CreditScoreRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CreditScoringService {

    private final UserRepository userRepository;
    private final CreditScoreRepository creditScoreRepository;

    private final RestTemplate restTemplate = new RestTemplate();

    private static final String ML_URL = "http://localhost:8000/credit-score";

    public CreditScoringResponseDTO calculateScore(CreditScoringRequestDTO request) {
        return restTemplate.postForObject(
                ML_URL,
                request,
                CreditScoringResponseDTO.class
        );
    }

    @Transactional
    public CreditScoringResponseDTO calculateScoreByUserId(Long userId) {
        CreditScoringRequestDTO request = buildRequestFromDatabase(userId);

        CreditScoringResponseDTO response = restTemplate.postForObject(
                ML_URL,
                request,
                CreditScoringResponseDTO.class
        );

        if (response == null) {
            throw new RuntimeException("ML service did not return a response");
        }

        saveOrUpdateCreditScore(userId, response.getBankingScore());

        return response;
    }

    private CreditScoringRequestDTO buildRequestFromDatabase(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        List<Microloan> loans = safeList(user.getLoans());
        List<Repayment> repayments = safeList(user.getRepayments());
        List<RiskAssessment> risks = safeList(user.getRiskAssessments());
        List<FinancialSnapshot> snapshots = safeList(user.getFinancialSnapshots());
        List<Project> projects = safeList(user.getProjects());

        CreditScoringRequestDTO dto = new CreditScoringRequestDTO();

        dto.setSalary(nvl(user.getSalary(), avgRiskSalary(risks)));

        dto.setEmail_verified(user.isEmailVerified() ? 1 : 0);
        dto.setBank_verified(isVerified(user.getBankVerificationStatus()) ? 1 : 0);
        dto.setId_verified(isVerified(user.getIdVerificationStatus()) ? 1 : 0);
        dto.setPayslip_verified(isVerified(user.getPayslipVerificationStatus()) ? 1 : 0);

        dto.setIs_owner(isOwner(user.getHousingStatus()) ? 1 : 0);
        dto.setIs_married(isMarried(user.getMaritalStatus()) ? 1 : 0);
        dto.setNumber_of_children(user.getNumberOfChildren() == null ? 0 : user.getNumberOfChildren());
        dto.setIs_active(user.getStatus() != null && user.getStatus().name().equalsIgnoreCase("ACTIVE") ? 1 : 0);

        dto.setTotal_loans((double) loans.size());
        dto.setLoan_approval_rate(rateLoans(loans, "APPROVED", "ACCEPTED", "ACTIVE"));
        dto.setLoan_rejection_rate(rateLoans(loans, "REJECTED", "REFUSED"));
        dto.setAvg_loan_amount(avgLoanAmount(loans));
        dto.setAvg_interest_rate(avgInterestRate(loans));
        dto.setAvg_duration(avgDuration(loans));
        dto.setHas_insurance(hasInsurance(loans) ? 1 : 0);

        dto.setTotal_repayments((double) repayments.size());
        dto.setLate_payment_rate(latePaymentRate(repayments));
        dto.setPayment_reliability(paymentReliability(repayments));
        dto.setTotal_paid_amount(totalPaidAmount(repayments));
        dto.setAvg_payment_amount(avgPaymentAmount(repayments));

        dto.setTotal_penalties(0.0);
        dto.setMonths_with_penalty(0.0);

        dto.setAvg_risk_score(avgRiskScore(risks));
        dto.setAvg_debt_ratio(avgDebtRatio(risks, snapshots));
        dto.setAvg_cash_flow(avgCashFlow(risks, snapshots));
        dto.setAvg_location_risk(avgLocationRisk(risks));
        dto.setAvg_sector_risk(avgSectorRisk(risks));
        dto.setHigh_risk_count(highRiskCount(risks));
        dto.setLow_risk_count(lowRiskCount(risks));
        dto.setApproved_reco(approvedRecommendationCount(risks, projects));
        dto.setNb_assessments((double) risks.size());

        dto.setAvg_revenue(avgRevenue(snapshots));
        dto.setAvg_cash_flow_fin(avgSnapshotCashFlow(snapshots));
        dto.setAvg_debt_ratio_fin(avgSnapshotDebtRatio(snapshots));
        dto.setPct_positive_cf(pctPositiveCashFlow(snapshots));

        return dto;
    }

    private void saveOrUpdateCreditScore(Long userId, Double score) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        CreditScore creditScore = user.getCreditScore();

        if (creditScore == null) {
            creditScore = CreditScore.builder()
                    .user(user)
                    .build();
        }

        creditScore.setScoreValue(score == null ? 0.0 : score);
        creditScore.setLastUpdated(LocalDateTime.now());

        creditScoreRepository.save(creditScore);
    }

    private <T> List<T> safeList(List<T> list) {
        return list == null ? new ArrayList<>() : list;
    }

    private boolean isVerified(VerificationStatus status) {
        return status != null && status.name().equalsIgnoreCase("VERIFIED");
    }

    private boolean isOwner(HousingStatus status) {
        if (status == null) return false;
        String s = status.name().toUpperCase();
        return s.contains("OWNER") || s.contains("PROPRIETAIRE") || s.contains("PROPRIÉTAIRE");
    }

    private boolean isMarried(MaritalStatus status) {
        if (status == null) return false;
        String s = status.name().toUpperCase();
        return s.contains("MARRIED") || s.contains("MARIE") || s.contains("MARIÉ");
    }

    private Double nvl(Double value, Double fallback) {
        return value == null ? fallback : value;
    }

    private Double avgRiskSalary(List<RiskAssessment> risks) {
        return risks.stream()
                .map(RiskAssessment::getSalary)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    private Double avgLoanAmount(List<Microloan> loans) {
        return loans.stream()
                .map(Microloan::getAmount)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    private Double avgInterestRate(List<Microloan> loans) {
        return loans.stream()
                .map(Microloan::getInterestRate)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(8.0);
    }

    private Double avgDuration(List<Microloan> loans) {
        return loans.stream()
                .map(Microloan::getDurationMonths)
                .filter(v -> v != null)
                .mapToDouble(Integer::doubleValue)
                .average()
                .orElse(24.0);
    }

    private boolean hasInsurance(List<Microloan> loans) {
        return loans.stream().anyMatch(l -> l.getInsurance() != null);
    }

    private Double rateLoans(List<Microloan> loans, String... acceptedStatuses) {
        if (loans.isEmpty()) return 0.0;

        long count = loans.stream()
                .filter(l -> l.getStatus() != null)
                .filter(l -> containsStatus(l.getStatus().name(), acceptedStatuses))
                .count();

        return count / (double) loans.size();
    }

    private boolean containsStatus(String value, String... statuses) {
        if (value == null) return false;

        for (String status : statuses) {
            if (value.equalsIgnoreCase(status)) {
                return true;
            }
        }

        return false;
    }

    private Double totalPaidAmount(List<Repayment> repayments) {
        return repayments.stream()
                .filter(r -> r.getStatus() != null && r.getStatus().equalsIgnoreCase("COMPLETED"))
                .map(Repayment::getAmount)
                .filter(v -> v != null)
                .mapToDouble(Float::doubleValue)
                .sum();
    }

    private Double avgPaymentAmount(List<Repayment> repayments) {
        return repayments.stream()
                .filter(r -> r.getStatus() != null && r.getStatus().equalsIgnoreCase("COMPLETED"))
                .map(Repayment::getAmount)
                .filter(v -> v != null)
                .mapToDouble(Float::doubleValue)
                .average()
                .orElse(0.0);
    }

    private Double paymentReliability(List<Repayment> repayments) {
        if (repayments.isEmpty()) return 0.0;

        long completed = repayments.stream()
                .filter(r -> r.getStatus() != null && r.getStatus().equalsIgnoreCase("COMPLETED"))
                .count();

        return completed / (double) repayments.size();
    }

    private Double latePaymentRate(List<Repayment> repayments) {
        if (repayments.isEmpty()) return 0.0;

        long lateOrFailed = repayments.stream()
                .filter(r -> r.getStatus() != null)
                .filter(r -> {
                    String s = r.getStatus().toUpperCase();
                    return s.contains("FAILED") || s.contains("LATE") || s.contains("PENDING");
                })
                .count();

        return lateOrFailed / (double) repayments.size();
    }

    private Double avgRiskScore(List<RiskAssessment> risks) {
        return risks.stream()
                .map(RiskAssessment::getRiskScore)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(50.0);
    }

    private Double avgDebtRatio(List<RiskAssessment> risks, List<FinancialSnapshot> snapshots) {
        double riskAvg = risks.stream()
                .map(RiskAssessment::getDebtRatio)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(Double.NaN);

        if (!Double.isNaN(riskAvg)) return riskAvg;

        return avgSnapshotDebtRatio(snapshots);
    }

    private Double avgCashFlow(List<RiskAssessment> risks, List<FinancialSnapshot> snapshots) {
        double riskAvg = risks.stream()
                .map(RiskAssessment::getCashFlow)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(Double.NaN);

        if (!Double.isNaN(riskAvg)) return riskAvg;

        return avgSnapshotCashFlow(snapshots);
    }

    private Double avgLocationRisk(List<RiskAssessment> risks) {
        return risks.stream()
                .map(RiskAssessment::getLocationRisk)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.3);
    }

    private Double avgSectorRisk(List<RiskAssessment> risks) {
        return risks.stream()
                .map(RiskAssessment::getSectorRisk)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.3);
    }

    private Double highRiskCount(List<RiskAssessment> risks) {
        return (double) risks.stream()
                .filter(r -> r.getRiskLevel() != null)
                .filter(r -> r.getRiskLevel().name().equalsIgnoreCase("HIGH"))
                .count();
    }

    private Double lowRiskCount(List<RiskAssessment> risks) {
        return (double) risks.stream()
                .filter(r -> r.getRiskLevel() != null)
                .filter(r -> r.getRiskLevel().name().equalsIgnoreCase("LOW"))
                .count();
    }

    private Integer approvedRecommendationCount(List<RiskAssessment> risks, List<Project> projects) {
        long approvedRiskReco = risks.stream()
                .map(RiskAssessment::getRecommendation)
                .filter(v -> v != null)
                .filter(v -> {
                    String s = v.toUpperCase();
                    return s.contains("APPROVE") || s.contains("ACCEPT") || s.contains("APPROU");
                })
                .count();

        long approvedProjects = projects.stream()
                .filter(p -> p.getStatus() != null)
                .filter(p -> {
                    String s = p.getStatus().toUpperCase();
                    return s.contains("APPROVED") || s.contains("ACCEPTED") || s.contains("ACTIVE");
                })
                .count();

        return (int) (approvedRiskReco + approvedProjects);
    }

    private Double avgRevenue(List<FinancialSnapshot> snapshots) {
        return snapshots.stream()
                .map(FinancialSnapshot::getTotalRevenue)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    private Double avgSnapshotCashFlow(List<FinancialSnapshot> snapshots) {
        return snapshots.stream()
                .map(FinancialSnapshot::getCashFlow)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    private Double avgSnapshotDebtRatio(List<FinancialSnapshot> snapshots) {
        return snapshots.stream()
                .map(FinancialSnapshot::getDebtRatio)
                .filter(v -> v != null)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.35);
    }

    private Double pctPositiveCashFlow(List<FinancialSnapshot> snapshots) {
        if (snapshots.isEmpty()) return 0.5;

        long positive = snapshots.stream()
                .filter(s -> s.getCashFlow() != null && s.getCashFlow() > 0)
                .count();

        return positive / (double) snapshots.size();
    }
}