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
    private final TmmService tmmService;

    public EarlyWithdrawalService(EarlyWithdrawalRepository repo,
                                  BlockedAccountRepository blockedRepo,
                                  TmmService tmmService) {
        this.repo = repo;
        this.blockedRepo = blockedRepo;
        this.tmmService = tmmService;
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

    private int calculateElapsedMonths(LocalDateTime startDate, LocalDateTime withdrawalDate) {
        if (startDate == null || withdrawalDate == null) {
            return 0;
        }

        int months = (int) ChronoUnit.MONTHS.between(
                startDate.toLocalDate(),
                withdrawalDate.toLocalDate()
        );

        return Math.max(months, 0);
    }

    private double roundAmount(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    /**
     * For savings early withdrawal only
     */
    private double calculateSavingsEarlyRateFromTmm(Double tmm) {
        if (tmm == null) {
            return 0.0;
        }

        double rate = tmm - 4.0;

        if (rate < 0.0) {
            rate = 0.0;
        }

        return roundAmount(rate);
    }

    /**
     * EPARGNE_FIXE
     * before 1 year => no interest
     * from 1 year => TMM - 4
     */
    private double calculateSavingsRefund(BlockedAccount ba, int elapsedYears, int elapsedMonths) {
        if (ba == null || ba.getAmount() == null) {
            return 0.0;
        }

        double capital = ba.getAmount();

        if (elapsedMonths < 12) {
            return roundAmount(capital);
        }

        Double currentTmm = tmmService.getCurrentTmm();
        double appliedRate = calculateSavingsEarlyRateFromTmm(currentTmm);
        double r = appliedRate / 100.0;

        double refundedAmount = capital + (capital * r * elapsedYears);
        return roundAmount(refundedAmount);
    }

    /**
     * COMPTE_BLOQUE_LONG_TERME
     * before 3 years => no interest
     * from 3 years => special formula:
     * x * (1+r)^1 * (1+r)^2 * ... * (1+r)^(n-1) * (1 + n*r)
     * where r = stored account rate = TMM - 2 at activation
     */
    private double calculateBlockedLongTermRefund(BlockedAccount ba, int elapsedYears) {
        if (ba == null || ba.getAmount() == null) {
            return 0.0;
        }

        double capital = ba.getAmount();

        if (elapsedYears < 3) {
            return roundAmount(capital);
        }

        if (ba.getInterestRate() == null) {
            return roundAmount(capital);
        }

        double r = ba.getInterestRate() / 100.0;
        int n = elapsedYears;

        double refundedAmount = capital;

        for (int year = 1; year <= n - 1; year++) {
            refundedAmount *= Math.pow(1 + r, year);
        }

        refundedAmount *= (1 + n * r);

        return roundAmount(refundedAmount);
    }

    private double calculateEarlyRefund(BlockedAccount ba, int elapsedYears, int elapsedMonths) {
        if (ba == null || ba.getProductType() == null) {
            return 0.0;
        }

        if (ba.getProductType() == BlockedAccountProductType.EPARGNE_FIXE) {
            return calculateSavingsRefund(ba, elapsedYears, elapsedMonths);
        }

        if (ba.getProductType() == BlockedAccountProductType.COMPTE_BLOQUE_LONG_TERME) {
            return calculateBlockedLongTermRefund(ba, elapsedYears);
        }

        return ba.getAmount() != null ? roundAmount(ba.getAmount()) : 0.0;
    }

    private double calculateAppliedInterestRate(BlockedAccount ba, int elapsedYears, int elapsedMonths) {
        if (ba == null || ba.getProductType() == null) {
            return 0.0;
        }

        if (ba.getProductType() == BlockedAccountProductType.EPARGNE_FIXE) {
            if (elapsedMonths < 12) {
                return 0.0;
            }

            Double currentTmm = tmmService.getCurrentTmm();
            return calculateSavingsEarlyRateFromTmm(currentTmm);
        }

        if (ba.getProductType() == BlockedAccountProductType.COMPTE_BLOQUE_LONG_TERME) {
            if (elapsedYears < 3) {
                return 0.0;
            }

            return ba.getInterestRate() != null ? roundAmount(ba.getInterestRate()) : 0.0;
        }

        return 0.0;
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
        int elapsedMonths = calculateElapsedMonths(ba.getStartDate(), withdrawalDate);

        double refundedAmount = calculateEarlyRefund(ba, elapsedYears, elapsedMonths);
        double appliedInterestRate = calculateAppliedInterestRate(ba, elapsedYears, elapsedMonths);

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
        int elapsedMonths = calculateElapsedMonths(ba.getStartDate(), withdrawalDate);

        double refundedAmount = calculateEarlyRefund(ba, elapsedYears, elapsedMonths);
        double appliedInterestRate = calculateAppliedInterestRate(ba, elapsedYears, elapsedMonths);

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