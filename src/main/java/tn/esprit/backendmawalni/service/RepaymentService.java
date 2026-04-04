package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Microloan;
import tn.esprit.backendmawalni.repository.MicroloanRepository;
import tn.esprit.backendmawalni.repository.RepaymentRepository;
import tn.esprit.backendmawalni.dto.RepaymentRequestDTO;
import tn.esprit.backendmawalni.dto.RepaymentResponseDTO;
import tn.esprit.backendmawalni.entities.Repayment;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RepaymentService {

    private final RepaymentRepository repaymentRepository;
    private final UserRepository      userRepository;
    private final MicroloanRepository microloanRepository;

    public List<RepaymentResponseDTO> getAll() {
        return repaymentRepository.findAll().stream()
                .map(this::toResponseDto).collect(Collectors.toList());
    }

    public RepaymentResponseDTO getById(Long id) {
        return repaymentRepository.findById(id)
                .map(this::toResponseDto)
                .orElseThrow(() -> new RuntimeException("Repayment not found: " + id));
    }

    // ✅ NOUVEAU — retourne tous les remboursements d'un prêt (utilisé par le plan et confirm-card)
    public List<RepaymentResponseDTO> getByLoanId(Long loanId) {
        return repaymentRepository.findByLoan_LoanId(loanId).stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    // ── Retourne les mois payés (PAID ou PENDING_VERIFICATION) ───────────────
    public List<Integer> getPaidMonths(Long loanId) {
        return repaymentRepository.findByLoan_LoanId(loanId).stream()
                .filter(r -> "PAID".equals(r.getStatus())
                        || "PENDING_VERIFICATION".equals(r.getStatus()))
                .map(Repayment::getInstalmentMonth)
                .filter(m -> m != null)
                .collect(Collectors.toList());
    }

    public RepaymentResponseDTO create(RepaymentRequestDTO dto) {
        if (dto.getLoanId() == null)
            throw new IllegalArgumentException("loanId is required.");

        Microloan loan = microloanRepository.findById(dto.getLoanId())
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + dto.getLoanId()));

        // ── Sequential payment check ──────────────────────────────────────────
        // The user cannot pay month N if month N-1 is not yet paid.
        if (dto.getInstalmentMonth() != null && dto.getInstalmentMonth() > 1) {
            int previousMonth = dto.getInstalmentMonth() - 1;
            boolean previousPaid = repaymentRepository.findByLoan_LoanId(dto.getLoanId()).stream()
                    .anyMatch(r -> previousMonth == r.getInstalmentMonth()
                            && ("PAID".equals(r.getStatus()) || "PENDING_VERIFICATION".equals(r.getStatus())));
            if (!previousPaid) {
                throw new IllegalStateException(
                        "Vous devez d'abord payer l'échéance " + previousMonth +
                        " avant de payer l'échéance " + dto.getInstalmentMonth() + ".");
            }
        }

        Repayment repayment = toEntity(dto);
        repayment.setLoan(loan);

        if (dto.getUserId() != null) {
            repayment.setUser(userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found: " + dto.getUserId())));
        } else {
            repayment.setUser(loan.getUser());
        }

        return toResponseDto(repaymentRepository.save(repayment));
    }

    public RepaymentResponseDTO update(Long id, RepaymentRequestDTO dto) {
        Repayment r = repaymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Repayment not found: " + id));
        updateEntity(r, dto);
        return toResponseDto(repaymentRepository.save(r));
    }

    public void delete(Long id) {
        if (!repaymentRepository.existsById(id))
            throw new RuntimeException("Repayment not found: " + id);
        repaymentRepository.deleteById(id);
    }

    // ── Mappings ──────────────────────────────────────────────────────────────
    private Repayment toEntity(RepaymentRequestDTO dto) {
        Repayment r = new Repayment();
        r.setAmount(dto.getAmount());
        r.setRepaymentDate(dto.getRepaymentDate());
        r.setStatus(dto.getStatus() != null ? dto.getStatus() : "PENDING_VERIFICATION");
        r.setPaymentMethod(dto.getPaymentMethod());
        r.setTransferReference(dto.getTransferReference());
        r.setBankName(dto.getBankName());
        r.setInstalmentMonth(dto.getInstalmentMonth());
        return r;
    }

    private RepaymentResponseDTO toResponseDto(Repayment r) {
        RepaymentResponseDTO dto = new RepaymentResponseDTO();
        dto.setRepaymentId(r.getRepaymentId());
        dto.setAmount(r.getAmount());
        dto.setRepaymentDate(r.getRepaymentDate());
        dto.setStatus(r.getStatus());
        dto.setPaymentMethod(r.getPaymentMethod());
        dto.setTransferReference(r.getTransferReference());
        dto.setBankName(r.getBankName());
        dto.setInstalmentMonth(r.getInstalmentMonth());
        dto.setLoanId(r.getLoan() != null ? r.getLoan().getLoanId() : null);
        dto.setUserId(r.getUser() != null ? r.getUser().getUserId() : null);
        return dto;
    }

    private void updateEntity(Repayment r, RepaymentRequestDTO dto) {
        if (dto.getAmount()        != null) r.setAmount(dto.getAmount());
        if (dto.getRepaymentDate() != null) r.setRepaymentDate(dto.getRepaymentDate());
        if (dto.getStatus()        != null) r.setStatus(dto.getStatus());
    }
}