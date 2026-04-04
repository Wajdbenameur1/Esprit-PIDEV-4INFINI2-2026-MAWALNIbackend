// tn.esprit.backendmawalni.service/MicroloanService.java
package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.MicroloanRequestDTO;
import tn.esprit.backendmawalni.dto.MicroloanResponseDTO;
import tn.esprit.backendmawalni.dto.RepaymentScheduleRowDTO;
import tn.esprit.backendmawalni.dto.SaveRepaymentPlanDTO;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.entities.Microloan;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.RepaymentScheduleRow;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import tn.esprit.backendmawalni.repository.InsuranceRepository;
import tn.esprit.backendmawalni.repository.MicroloanRepository;
import tn.esprit.backendmawalni.repository.ProjectRepository;
import tn.esprit.backendmawalni.repository.RepaymentScheduleRowRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MicroloanService {

    private final MicroloanRepository microloanRepository;
    private final UserRepository userRepository;
    private final InsuranceRepository insuranceRepository;
    private final ProjectRepository projectRepository;
    private final RepaymentScheduleRowRepository scheduleRepository;

    // ── GET ALL ───────────────────────────────────────────────────────────────
    public List<MicroloanResponseDTO> getAll() {
        return microloanRepository.findAll().stream()
                .map(this::toResponseDto).collect(Collectors.toList());
    }

    // ── GET BY USER EMAIL ─────────────────────────────────────────────────────
    public List<MicroloanResponseDTO> getByUserEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));
        return microloanRepository.findByUser(user).stream()
                .map(this::toResponseDto).collect(Collectors.toList());
    }

    // ── GET ONE ───────────────────────────────────────────────────────────────
    public MicroloanResponseDTO getById(Long id) {
        return microloanRepository.findById(id)
                .map(this::toResponseDto)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 1 — Client submits request
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO submitRequest(MicroloanRequestDTO dto, String userEmail) {

        if (dto.getAmount() == null || dto.getAmount() < 200)
            throw new IllegalArgumentException("Le montant minimum est 200 TND.");

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found: " + userEmail));

        // Note: borrowing capacity check is deferred to admin approval
        // (admin chooses duration, so max amount cannot be validated at submission time)

        Microloan loan = new Microloan();
        loan.setAmount(dto.getAmount());
        loan.setDurationMonths(null);   // set by admin at approval
        loan.setRequestDate(LocalDate.now());
        loan.setStatus(LoanStatus.PENDING);
        loan.setInterestRate(null);
        loan.setRepaymentMethod(null);
        loan.setUser(user);

        if (dto.getProjectId() != null && dto.getProjectId() > 0) {
            Project project = projectRepository.findById(dto.getProjectId())
                    .orElseThrow(() -> new RuntimeException("Project not found with id: " + dto.getProjectId()));

            if (project.getUser() == null || !project.getUser().getUserId().equals(user.getUserId())) {
                throw new IllegalArgumentException("This project does not belong to you.");
            }

            loan.setProject(project);
            System.out.println("✅ Project ID " + dto.getProjectId() + " successfully linked to microloan for user " + userEmail);
        }

        Microloan saved = microloanRepository.save(loan);
        return toResponseDto(saved);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // CLIENT — Modifier son propre microloan (seulement si PENDING)
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO updateMyLoan(Long id, MicroloanRequestDTO dto, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found: " + userEmail));

        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        // Vérifier que le prêt appartient bien à cet utilisateur
        if (!loan.getUser().getUserId().equals(user.getUserId()))
            throw new IllegalArgumentException("This loan does not belong to you.");

        // ✅ Modification uniquement autorisée si PENDING
        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException(
                    "This loan cannot be modified. Only PENDING loans can be edited. Current status: " + loan.getStatus());

        if (dto.getAmount() != null && dto.getAmount() <= 0)
            throw new IllegalArgumentException("Amount must be greater than zero.");

        // Vérification de capacité d'emprunt
        if (user.getSalary() != null && user.getSalary() > 0 && dto.getAmount() != null) {
            int duration = dto.getDurationMonths() != null ? dto.getDurationMonths() : loan.getDurationMonths();
            double maxAmount = user.getSalary() * 0.4 * duration;
            if (dto.getAmount() > maxAmount) {
                throw new IllegalArgumentException(
                        String.format("Amount %.2f exceeds your borrowing capacity of %.2f TND.",
                                dto.getAmount(), maxAmount));
            }
        }

        // Seul le montant est modifiable par le client (la durée est fixée par l'admin à l'approbation)
        if (dto.getAmount() != null)         loan.setAmount(dto.getAmount());

        return toResponseDto(microloanRepository.save(loan));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // CLIENT — Supprimer son propre microloan (seulement si PENDING)
    // ══════════════════════════════════════════════════════════════════════════
    public void deleteMyLoan(Long id, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found: " + userEmail));

        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        // Vérifier que le prêt appartient bien à cet utilisateur
        if (!loan.getUser().getUserId().equals(user.getUserId()))
            throw new IllegalArgumentException("This loan does not belong to you.");

        // ✅ Suppression uniquement autorisée si PENDING
        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException(
                    "This loan cannot be deleted. Only PENDING loans can be cancelled. Current status: " + loan.getStatus());

        microloanRepository.deleteById(id);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 2a — Admin APPROVES loan
    //   mdtRate        : current MDT value entered by admin (e.g. 8.0 %)
    //   finalRate      : MDT + 8 % (fixed spread)  — stored as interestRate
    //   durationMonths : repayment period chosen by admin
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO approveLoan(Long id, Double mdtRate, Integer durationMonths) {
        if (mdtRate == null || mdtRate < 0)
            throw new IllegalArgumentException("MDT rate must be >= 0.");
        if (durationMonths == null || durationMonths <= 0)
            throw new IllegalArgumentException("Duration must be greater than zero.");

        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException("Only PENDING loans can be approved. Current: " + loan.getStatus());

        double finalRate = Math.round((mdtRate + 8.0) * 100.0) / 100.0;   // MDT + fixed 8 % spread

        loan.setStatus(LoanStatus.APPROVED);
        loan.setInterestRate(finalRate);
        loan.setDurationMonths(durationMonths);

        return toResponseDto(microloanRepository.save(loan));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 2b — Admin REJECTS
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO rejectLoan(Long id) {
        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException("Only PENDING loans can be rejected.");

        loan.setStatus(LoanStatus.REJECTED);
        return toResponseDto(microloanRepository.save(loan));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 3 — Client confirms repayment plan + insurance
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO confirmPlan(Long id, MicroloanRequestDTO dto) {
        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        if (loan.getStatus() != LoanStatus.APPROVED)
            throw new IllegalStateException("Loan must be APPROVED to confirm plan.");

        if (dto.getRepaymentMethod() != null)
            loan.setRepaymentMethod(dto.getRepaymentMethod());

        if (dto.getInsuranceId() != null) {
            Insurance insurance = insuranceRepository.findById(dto.getInsuranceId())
                    .orElseThrow(() -> new RuntimeException("Insurance not found: " + dto.getInsuranceId()));
            loan.setInsurance(insurance);
            insurance.setMicroloan(loan);
        }

        loan.setStatus(LoanStatus.DISBURSED);
        return toResponseDto(microloanRepository.save(loan));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // REPAYMENT PLAN — Save the full amortisation schedule to DB
    //   Called by Angular immediately after confirmPlan succeeds.
    //   Idempotent: replaces any previously saved plan for the same loan.
    // ══════════════════════════════════════════════════════════════════════════
    @Transactional
    public List<RepaymentScheduleRowDTO> saveRepaymentPlan(Long loanId,
                                                           SaveRepaymentPlanDTO dto) {
        Microloan loan = microloanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + loanId));

        if (dto.getRows() == null || dto.getRows().isEmpty())
            throw new IllegalArgumentException("Repayment plan rows must not be empty.");

        // Delete previous plan if any (idempotent)
        scheduleRepository.deleteByMicroloan(loan);

        List<RepaymentScheduleRow> rows = dto.getRows().stream().map(r -> {
            RepaymentScheduleRow row = new RepaymentScheduleRow();
            row.setMicroloan(loan);
            row.setMonth(r.getMonth());
            row.setPrincipal(r.getPrincipal());
            row.setInterest(r.getInterest());
            row.setTotal(r.getTotal());
            row.setBalance(r.getBalance());
            row.setPenaltyAmount(0.0);
            // Due date = disbursement date + month number
            java.time.LocalDate base = loan.getRequestDate() != null
                    ? loan.getRequestDate() : java.time.LocalDate.now();
            row.setDueDate(base.plusMonths(r.getMonth()));
            return row;
        }).collect(Collectors.toList());

        List<RepaymentScheduleRow> saved = scheduleRepository.saveAll(rows);
        return saved.stream().map(this::toScheduleDto).collect(Collectors.toList());
    }

    // ── GET repayment plan from DB ────────────────────────────────────────────
    public List<RepaymentScheduleRowDTO> getRepaymentPlan(Long loanId) {
        Microloan loan = microloanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + loanId));

        return scheduleRepository.findByMicroloanOrderByMonthAsc(loan)
                .stream().map(this::toScheduleDto).collect(Collectors.toList());
    }

    // ── Check whether a plan exists ───────────────────────────────────────────
    public boolean hasSavedPlan(Long loanId) {
        return microloanRepository.findById(loanId)
                .map(scheduleRepository::existsByMicroloan)
                .orElse(false);
    }

    // ── Mapping helper ────────────────────────────────────────────────────────
    private RepaymentScheduleRowDTO toScheduleDto(RepaymentScheduleRow r) {
        RepaymentScheduleRowDTO dto = new RepaymentScheduleRowDTO();
        dto.setRowId(r.getRowId());
        dto.setMonth(r.getMonth());
        dto.setPrincipal(r.getPrincipal());
        dto.setInterest(r.getInterest());
        dto.setTotal(r.getTotal());
        dto.setBalance(r.getBalance());
        dto.setPenaltyAmount(r.getPenaltyAmount() != null ? r.getPenaltyAmount() : 0.0);
        dto.setDueDate(r.getDueDate());
        dto.setOverdue(r.getDueDate() != null && java.time.LocalDate.now().isAfter(r.getDueDate()));
        return dto;
    }

    // ── ADMIN: full create ────────────────────────────────────────────────────
    public MicroloanResponseDTO create(MicroloanRequestDTO dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Microloan loan = toEntity(dto);
        loan.setUser(user);

        if (dto.getProjectId() != null) {
            Project project = projectRepository.findById(dto.getProjectId())
                    .orElseThrow(() -> new RuntimeException("Project not found"));
            loan.setProject(project);
        }

        if (dto.getInsuranceId() != null) {
            Insurance ins = insuranceRepository.findById(dto.getInsuranceId())
                    .orElseThrow(() -> new RuntimeException("Insurance not found"));
            loan.setInsurance(ins);
            ins.setMicroloan(loan);
        }

        return toResponseDto(microloanRepository.save(loan));
    }

    // ── ADMIN: update ─────────────────────────────────────────────────────────
    public MicroloanResponseDTO update(Long id, MicroloanRequestDTO dto) {
        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found"));
        updateEntity(loan, dto);
        return toResponseDto(microloanRepository.save(loan));
    }

    // ── Delete (ADMIN) ────────────────────────────────────────────────────────
    public void delete(Long id) {
        microloanRepository.deleteById(id);
    }

    // ── Mappings ──────────────────────────────────────────────────────────────
    private Microloan toEntity(MicroloanRequestDTO dto) {
        Microloan m = new Microloan();
        m.setAmount(dto.getAmount());
        m.setInterestRate(dto.getInterestRate());
        m.setDurationMonths(dto.getDurationMonths());
        m.setRepaymentMethod(dto.getRepaymentMethod());
        m.setRequestDate(dto.getRequestDate() != null ? dto.getRequestDate() : LocalDate.now());
        m.setStatus(dto.getStatus() != null ? dto.getStatus() : LoanStatus.PENDING);
        return m;
    }

    public MicroloanResponseDTO toResponseDto(Microloan m) {
        MicroloanResponseDTO dto = new MicroloanResponseDTO();
        dto.setLoanId(m.getLoanId());
        dto.setAmount(m.getAmount());
        dto.setInterestRate(m.getInterestRate());
        dto.setDurationMonths(m.getDurationMonths());
        dto.setRepaymentMethod(m.getRepaymentMethod());
        dto.setRequestDate(m.getRequestDate());
        dto.setStatus(m.getStatus());

        if (m.getUser() != null) {
            dto.setUserId(m.getUser().getUserId());
            dto.setUserName(m.getUser().getName());
            dto.setUserEmail(m.getUser().getEmail());
        }

        // ✅ Project id + projectName
        if (m.getProject() != null) {
            dto.setProjectId(m.getProject().getProjectId());
            dto.setProjectName(m.getProject().getProjectName());
        } else {
            dto.setProjectId(null);
            dto.setProjectName(null);
        }

        dto.setInsuranceId(m.getInsurance() != null ? m.getInsurance().getInsuranceId() : null);

        return dto;
    }

    private void updateEntity(Microloan m, MicroloanRequestDTO dto) {
        if (dto.getAmount() != null)         m.setAmount(dto.getAmount());
        if (dto.getInterestRate() != null)   m.setInterestRate(dto.getInterestRate());
        if (dto.getDurationMonths() != null)  m.setDurationMonths(dto.getDurationMonths());
        if (dto.getRepaymentMethod() != null) m.setRepaymentMethod(dto.getRepaymentMethod());
        if (dto.getRequestDate() != null)    m.setRequestDate(dto.getRequestDate());
        if (dto.getStatus() != null)         m.setStatus(dto.getStatus());
    }
}