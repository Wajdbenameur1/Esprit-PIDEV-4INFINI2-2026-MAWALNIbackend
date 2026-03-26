package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import tn.esprit.backendmawalni.repository.InsuranceRepository;
import tn.esprit.backendmawalni.repository.MicroloanRepository;
import tn.esprit.backendmawalni.dto.MicroloanRequestDTO;
import tn.esprit.backendmawalni.dto.MicroloanResponseDTO;
import tn.esprit.backendmawalni.entities.Microloan;
import tn.esprit.backendmawalni.repository.ProjectRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MicroloanService {

    private final MicroloanRepository microloanRepository;
    private final UserRepository      userRepository;
    private final InsuranceRepository insuranceRepository;
    private final ProjectRepository   projectRepository;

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
    // PHASE 1 — Client submits: amount + duration only → status PENDING
    // interestRate is NOT set here — admin sets it on approval
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO submitRequest(MicroloanRequestDTO dto, String userEmail) {

        if (dto.getAmount() == null || dto.getAmount() <= 0)
            throw new IllegalArgumentException("Amount must be greater than zero.");
        if (dto.getDurationMonths() == null || dto.getDurationMonths() <= 0)
            throw new IllegalArgumentException("Duration must be greater than zero.");

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found: " + userEmail));

        // Capacity check: C = salary × 40% × durationMonths
        if (user.getSalary() != null && user.getSalary() > 0) {
            double maxAmount = user.getSalary() * 0.4 * dto.getDurationMonths();
            if (dto.getAmount() > maxAmount)
                throw new IllegalArgumentException(
                        String.format("Amount %.2f exceeds your borrowing capacity of %.2f TND.",
                                dto.getAmount(), maxAmount));
        }

        Microloan loan = new Microloan();
        loan.setAmount(dto.getAmount());
        loan.setDurationMonths(dto.getDurationMonths());
        loan.setRequestDate(LocalDate.now());  // always today
        loan.setStatus(LoanStatus.PENDING);    // always PENDING
        loan.setInterestRate(null);            // set by admin after approval
        loan.setRepaymentMethod(null);         // set by client after approval
        loan.setUser(user);

        return toResponseDto(microloanRepository.save(loan));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 2a — Admin APPROVES + sets interest rate
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO approveLoan(Long id, Double interestRate) {
        if (interestRate == null || interestRate <= 0)
            throw new IllegalArgumentException("Interest rate must be positive.");

        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException(
                    "Only PENDING loans can be approved. Current: " + loan.getStatus());

        loan.setStatus(LoanStatus.APPROVED);
        loan.setInterestRate(interestRate);

        return toResponseDto(microloanRepository.save(loan));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 2b — Admin REJECTS
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO rejectLoan(Long id) {
        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException(
                    "Only PENDING loans can be rejected. Current: " + loan.getStatus());

        loan.setStatus(LoanStatus.REJECTED);
        return toResponseDto(microloanRepository.save(loan));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 3 — Client CONFIRMS plan + insurance (only if APPROVED)
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO confirmPlan(Long id, MicroloanRequestDTO dto) {
        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        if (loan.getStatus() != LoanStatus.APPROVED)
            throw new IllegalStateException(
                    "Loan must be APPROVED to confirm a plan. Current: " + loan.getStatus());

        if (dto.getRepaymentMethod() != null)
            loan.setRepaymentMethod(dto.getRepaymentMethod());

        if (dto.getInsuranceId() != null) {
            Insurance insurance = insuranceRepository.findById(dto.getInsuranceId())
                    .orElseThrow(() -> new RuntimeException("Insurance not found: " + dto.getInsuranceId()));

            if (insurance.getMicroloan() != null
                    && !insurance.getMicroloan().getLoanId().equals(id))
                throw new IllegalStateException("This insurance is already linked to another loan.");

            loan.setInsurance(insurance);
            insurance.setMicroloan(loan);
        }

        loan.setStatus(LoanStatus.DISBURSED);
        return toResponseDto(microloanRepository.save(loan));
    }

    // ── ADMIN: full create ────────────────────────────────────────────────────
    public MicroloanResponseDTO create(MicroloanRequestDTO dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found: " + dto.getUserId()));

        Microloan loan = toEntity(dto);
        loan.setUser(user);

        if (dto.getProjectId() != null)
            loan.setProject(projectRepository.findById(dto.getProjectId())
                    .orElseThrow(() -> new RuntimeException("Project not found")));

        if (dto.getInsuranceId() != null) {
            Insurance ins = insuranceRepository.findById(dto.getInsuranceId())
                    .orElseThrow(() -> new RuntimeException("Insurance not found"));
            if (ins.getMicroloan() != null)
                throw new IllegalStateException("Insurance already linked to loan: " + ins.getMicroloan().getLoanId());
            loan.setInsurance(ins);
            ins.setMicroloan(loan);
        }

        return toResponseDto(microloanRepository.save(loan));
    }

    // ── ADMIN: update ─────────────────────────────────────────────────────────
    public MicroloanResponseDTO update(Long id, MicroloanRequestDTO dto) {
        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));
        updateEntity(loan, dto);
        return toResponseDto(microloanRepository.save(loan));
    }

    // ── Delete ────────────────────────────────────────────────────────────────
    public void delete(Long id) {
        if (!microloanRepository.existsById(id))
            throw new RuntimeException("Microloan not found: " + id);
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

// ── Remplacer la méthode toResponseDto dans MicroloanService.java ────────────

    public MicroloanResponseDTO toResponseDto(Microloan m) {
        MicroloanResponseDTO dto = new MicroloanResponseDTO();
        dto.setLoanId(m.getLoanId());
        dto.setAmount(m.getAmount());
        dto.setInterestRate(m.getInterestRate());
        dto.setDurationMonths(m.getDurationMonths());       // ← new
        dto.setRepaymentMethod(m.getRepaymentMethod());     // ← new
        dto.setRequestDate(m.getRequestDate());
        dto.setStatus(m.getStatus());

        // ── User info for admin display ──────────────────────────────────
        if (m.getUser() != null) {
            dto.setUserId(m.getUser().getUserId());
            dto.setUserName(m.getUser().getName());         // ← new
            dto.setUserEmail(m.getUser().getEmail());       // ← new
        }

        dto.setProjectId(m.getProject()     != null ? m.getProject().getProjectId()       : null);
        dto.setInsuranceId(m.getInsurance() != null ? m.getInsurance().getInsuranceId()   : null);
        return dto;
    }
    private void updateEntity(Microloan m, MicroloanRequestDTO dto) {
        if (dto.getAmount()          != null) m.setAmount(dto.getAmount());
        if (dto.getInterestRate()    != null) m.setInterestRate(dto.getInterestRate());
        if (dto.getDurationMonths()  != null) m.setDurationMonths(dto.getDurationMonths());
        if (dto.getRepaymentMethod() != null) m.setRepaymentMethod(dto.getRepaymentMethod());
        if (dto.getRequestDate()     != null) m.setRequestDate(dto.getRequestDate());
        if (dto.getStatus()          != null) m.setStatus(dto.getStatus());
    }
}