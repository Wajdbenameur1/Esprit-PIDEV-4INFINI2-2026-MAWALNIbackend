package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.EarlyWithdrawalAdminResponseDTO;
import tn.esprit.backendmawalni.dto.EarlyWithdrawalRequestDTO;
import tn.esprit.backendmawalni.dto.EarlyWithdrawalResponseDTO;
import tn.esprit.backendmawalni.entities.BlockedAccount;
import tn.esprit.backendmawalni.entities.EarlyWithdrawal;
import tn.esprit.backendmawalni.entities.Expenses;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.Revenue;
import tn.esprit.backendmawalni.entities.RiskAssessment;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountProductType;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.repository.BlockedAccountRepository;
import tn.esprit.backendmawalni.repository.EarlyWithdrawalRepository;
import tn.esprit.backendmawalni.repository.RiskAssessmentRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class EarlyWithdrawalService {

    private final EarlyWithdrawalRepository repo;
    private final BlockedAccountRepository blockedRepo;

    public EarlyWithdrawalService(EarlyWithdrawalRepository repo,
                                  BlockedAccountRepository blockedRepo) {
        this.repo = repo;
        this.blockedRepo = blockedRepo;
    }

    private EarlyWithdrawalResponseDTO toDTO(EarlyWithdrawal ew) {
        return EarlyWithdrawalResponseDTO.builder()
                .earlyWithdrawalId(ew.getWithdrawalId())
                .refundedAmount(ew.getRefundedAmount())
                .appliedInterestRate(ew.getAppliedInterestRate())
                .withdrawalDate(ew.getWithdrawalDate())
                .blockedAccountId(
                        ew.getBlockedAccount() != null ? ew.getBlockedAccount().getBlockedAccountId() : null
                )
                .build();
    }

    private EarlyWithdrawalAdminResponseDTO toAdminDTO(EarlyWithdrawal ew) {
        BlockedAccount ba = ew.getBlockedAccount();
        User user = ba != null ? ba.getUser() : null;

        return EarlyWithdrawalAdminResponseDTO.builder()
                .withdrawalId(ew.getWithdrawalId())
                .blockedAccountId(ba != null ? ba.getBlockedAccountId() : null)
                .userId(user != null ? user.getUserId() : null)
                .clientName(user != null ? user.getName() : "-")
                .clientEmail(user != null ? user.getEmail() : "-")
                .refundedAmount(ew.getRefundedAmount())
                .appliedInterestRate(ew.getAppliedInterestRate())
                .withdrawalDate(ew.getWithdrawalDate())
                .build();
    }

    public List<EarlyWithdrawalAdminResponseDTO> getAllForAdmin() {
        return repo.findAll().stream().map(this::toAdminDTO).toList();
    }

    private boolean isShortTerm(BlockedAccount ba) {
        return ba.getProductType() == BlockedAccountProductType.EPARGNE_FIXE;
    }

    private int calculateElapsedYears(LocalDateTime startDate, LocalDateTime withdrawalDate) {
        if (startDate == null || withdrawalDate == null) {
            return 0;
        }

        int years = (int) ChronoUnit.YEARS.between(
                startDate.toLocalDate(),
                withdrawalDate.toLocalDate()
        );

        return Math.max(years, 0);
    }

    private double calculateShortTermRefund(BlockedAccount ba) {
        return ba.getAmount() != null ? ba.getAmount() : 0.0;
    }

    private double calculateLongTermRefund(BlockedAccount ba, int elapsedYears) {
        if (ba.getAmount() == null) {
            return 0.0;
        }

        if (elapsedYears <= 0 || ba.getInterestRate() == null) {
            return ba.getAmount();
        }

        double annualRate = ba.getInterestRate() / 100.0;
        double grossAmount = ba.getAmount() * Math.pow(1 + annualRate, elapsedYears);
        double earnedInterest = grossAmount - ba.getAmount();

        double penaltyRate = ba.getPenaltyRate() != null ? ba.getPenaltyRate() : 30.0;
        double netInterest = earnedInterest * (1 - penaltyRate / 100.0);

        return ba.getAmount() + netInterest;
    }

    public EarlyWithdrawalResponseDTO add(Long blockedAccountId, EarlyWithdrawalRequestDTO dto) {

        BlockedAccount ba = blockedRepo.findById(blockedAccountId)
                .orElseThrow(() -> new IllegalArgumentException("BlockedAccount not found"));

        if (ba.getStatus() != BlockedAccountStatus.ACTIVE) {
            throw new IllegalStateException("Early withdrawal is allowed only for ACTIVE blocked accounts");
        }

        EarlyWithdrawal existing = repo.findByBlockedAccount_BlockedAccountId(blockedAccountId);
        if (existing != null) {
            throw new IllegalStateException("EarlyWithdrawal already exists for this BlockedAccount");
        }

        LocalDateTime withdrawalDate = dto.getWithdrawalDate() != null
                ? dto.getWithdrawalDate()
                : LocalDateTime.now();

        int elapsedYears = calculateElapsedYears(ba.getStartDate(), withdrawalDate);

        double refundedAmount;
        double appliedInterestRate;

        if (isShortTerm(ba)) {
            refundedAmount = calculateShortTermRefund(ba);
            appliedInterestRate = 0.0;
        } else {
            refundedAmount = calculateLongTermRefund(ba, elapsedYears);
            appliedInterestRate = elapsedYears > 0 && ba.getInterestRate() != null
                    ? ba.getInterestRate()
                    : 0.0;
        }

        EarlyWithdrawal ew = new EarlyWithdrawal();
        ew.setBlockedAccount(ba);
        ew.setRefundedAmount(refundedAmount);
        ew.setAppliedInterestRate(appliedInterestRate);
        ew.setWithdrawalDate(withdrawalDate);

        EarlyWithdrawal saved = repo.save(ew);

        ba.setRefundedAmount(refundedAmount);
        ba.setElapsedYearsAtWithdrawal(elapsedYears);
        ba.setStatus(BlockedAccountStatus.WITHDRAWN_EARLY);
        blockedRepo.save(ba);

        return toDTO(saved);
    }

    public List<EarlyWithdrawalResponseDTO> getAll() {
        return repo.findAll().stream().map(this::toDTO).toList();
    }

    public EarlyWithdrawalResponseDTO getById(Long id) {
        return repo.findById(id).map(this::toDTO).orElse(null);
    }

    public EarlyWithdrawalResponseDTO getByBlockedAccount(Long blockedAccountId) {
        EarlyWithdrawal ew = repo.findByBlockedAccount_BlockedAccountId(blockedAccountId);
        return ew != null ? toDTO(ew) : null;
    }

    public EarlyWithdrawalResponseDTO update(Long id, EarlyWithdrawalRequestDTO dto) {
        EarlyWithdrawal ew = repo.findById(id).orElse(null);
        if (ew == null) return null;

        BlockedAccount ba = ew.getBlockedAccount();
        if (ba == null) {
            throw new IllegalStateException("Blocked account not found for this early withdrawal");
        }

        LocalDateTime withdrawalDate = dto.getWithdrawalDate() != null
                ? dto.getWithdrawalDate()
                : ew.getWithdrawalDate();

        int elapsedYears = calculateElapsedYears(ba.getStartDate(), withdrawalDate);

        double refundedAmount;
        double appliedInterestRate;

        if (isShortTerm(ba)) {
            refundedAmount = calculateShortTermRefund(ba);
            appliedInterestRate = 0.0;
        } else {
            refundedAmount = calculateLongTermRefund(ba, elapsedYears);
            appliedInterestRate = elapsedYears > 0 && ba.getInterestRate() != null
                    ? ba.getInterestRate()
                    : 0.0;
        }

        ew.setRefundedAmount(refundedAmount);
        ew.setAppliedInterestRate(appliedInterestRate);
        ew.setWithdrawalDate(withdrawalDate);

        EarlyWithdrawal updated = repo.save(ew);

        ba.setRefundedAmount(refundedAmount);
        ba.setElapsedYearsAtWithdrawal(elapsedYears);
        ba.setStatus(BlockedAccountStatus.WITHDRAWN_EARLY);
        blockedRepo.save(ba);

        return toDTO(updated);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    @Service
    @RequiredArgsConstructor
    public static class RiskAssessmentService {

        private final RiskAssessmentRepository riskRepository;
        private final RevenueService revenueService;
        private final ExpensesService expensesService;

        public RiskAssessment calculateRisk(Project project) {
            List<Revenue> revenues = revenueService.getByProject(project);
            List<Expenses> expenses = expensesService.getByProject(project);

            double totalRevenue = revenues.stream().mapToDouble(Revenue::getAmount).sum();
            double totalExpenses = expenses.stream().mapToDouble(Expenses::getAmount).sum();
            double cashFlow = totalRevenue - totalExpenses;

            RiskAssessment risk = new RiskAssessment();
            risk.setProject(project);
            risk.setCashFlow(cashFlow);
            risk.setAssessmentDate(LocalDate.now());

            return riskRepository.save(risk);
        }

        public List<RiskAssessment> getAll() {
            return riskRepository.findAll();
        }

        public RiskAssessment getById(Long id) {
            return riskRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("RiskAssessment not found with id: " + id));
        }

        public boolean delete(Long id) {
            if (!riskRepository.existsById(id)) return false;
            riskRepository.deleteById(id);
            return true;
        }
    }
}