package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.EarlyWithdrawalRequestDTO;
import tn.esprit.backendmawalni.dto.EarlyWithdrawalResponseDTO;
import tn.esprit.backendmawalni.entities.*;
import tn.esprit.backendmawalni.repository.BlockedAccountRepository;
import tn.esprit.backendmawalni.repository.EarlyWithdrawalRepository;
import tn.esprit.backendmawalni.repository.RiskAssessmentRepository;
import tn.esprit.backendmawalni.service.RevenueService;

import java.time.LocalDate;
import java.time.LocalDateTime;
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

    // CREATE (OneToOne: blockedAccount can have only one earlyWithdrawal)
    public EarlyWithdrawalResponseDTO add(Long blockedAccountId, EarlyWithdrawalRequestDTO dto) {

        BlockedAccount ba = blockedRepo.findById(blockedAccountId)
                .orElseThrow(() -> new IllegalArgumentException("BlockedAccount not found"));

        // if already exists -> either throw OR update existing
        EarlyWithdrawal existing = repo.findByBlockedAccount_BlockedAccountId(blockedAccountId);
        if (existing != null) {
            // Option A: throw (strict one-to-one)
            throw new IllegalStateException("EarlyWithdrawal already exists for this BlockedAccount");

            // Option B (بدل throw): تعمل update تلقائي (comment throw وفكّ comment هذا)
            /*
            existing.setRefundedAmount(dto.getRefundedAmount());
            existing.setAppliedInterestRate(dto.getAppliedInterestRate());
            existing.setWithdrawalDate(dto.getWithdrawalDate() != null ? dto.getWithdrawalDate() : existing.getWithdrawalDate());
            return toDTO(repo.save(existing));
            */
        }

        EarlyWithdrawal ew = new EarlyWithdrawal();
        ew.setBlockedAccount(ba);
        ew.setRefundedAmount(dto.getRefundedAmount());
        ew.setAppliedInterestRate(dto.getAppliedInterestRate());
        ew.setWithdrawalDate(dto.getWithdrawalDate() != null ? dto.getWithdrawalDate() : LocalDateTime.now());

        return toDTO(repo.save(ew));
    }

    // READ ALL
    public List<EarlyWithdrawalResponseDTO> getAll() {
        return repo.findAll().stream().map(this::toDTO).toList();
    }

    // READ ONE
    public EarlyWithdrawalResponseDTO getById(Long id) {
        return repo.findById(id).map(this::toDTO).orElse(null);
    }

    // READ BY blockedAccount
    public EarlyWithdrawalResponseDTO getByBlockedAccount(Long blockedAccountId) {
        EarlyWithdrawal ew = repo.findByBlockedAccount_BlockedAccountId(blockedAccountId);
        return ew != null ? toDTO(ew) : null;
    }

    // UPDATE
    public EarlyWithdrawalResponseDTO update(Long id, EarlyWithdrawalRequestDTO dto) {
        EarlyWithdrawal ew = repo.findById(id).orElse(null);
        if (ew == null) return null;

        ew.setRefundedAmount(dto.getRefundedAmount());
        ew.setAppliedInterestRate(dto.getAppliedInterestRate());
        ew.setWithdrawalDate(dto.getWithdrawalDate() != null ? dto.getWithdrawalDate() : ew.getWithdrawalDate());

        return toDTO(repo.save(ew));
    }

    // DELETE
    public void delete(Long id) {
        repo.deleteById(id);
    }

    @Service
    @RequiredArgsConstructor
    public static class RiskAssessmentService {

        private final RiskAssessmentRepository riskRepository;
        private final RevenueService revenueService;
        private final ExpensesService expensesService;

        // ─── CALCUL DU RISQUE ───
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

            // ⚠️ Ici tu peux ajouter d'autres calculs : debtRatio, salary, creditScore, sectorRisk, etc.

            return riskRepository.save(risk);
        }

        // ─── GET ALL ───
        public List<RiskAssessment> getAll() {
            return riskRepository.findAll();
        }

        // Optionnel : GET BY ID
        public RiskAssessment getById(Long id) {
            return riskRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("RiskAssessment not found with id: " + id));
        }

        // Optionnel : DELETE
        public boolean delete(Long id) {
            if (!riskRepository.existsById(id)) return false;
            riskRepository.deleteById(id);
            return true;
        }
    }
}