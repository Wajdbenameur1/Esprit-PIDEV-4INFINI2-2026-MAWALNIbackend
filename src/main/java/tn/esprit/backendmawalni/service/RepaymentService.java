package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Microloan;
import tn.esprit.backendmawalni.entities.User;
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
    private final UserRepository userRepository;
    private final MicroloanRepository microloanRepository;

    public List<RepaymentResponseDTO> getAll() {
        return repaymentRepository.findAll().stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    public RepaymentResponseDTO getById(Long id) {
        return repaymentRepository.findById(id)
                .map(this::toResponseDto)
                .orElseThrow(() -> new RuntimeException("Repayment not found"));
    }

    public RepaymentResponseDTO create(RepaymentRequestDTO dto) {
        Repayment repayment = toEntity(dto);
        if (dto.getLoanId() == null) {
            throw new IllegalArgumentException("loanId est obligatoire pour un remboursement");
        }
        Microloan loan = microloanRepository.findById(dto.getLoanId())
                .orElseThrow(() -> new RuntimeException("Microloan non trouvé : " + dto.getLoanId()));

        repayment.setLoan(loan);

        // 2. User obligatoire (ou optionnel selon ton besoin)
        if (dto.getUserId() != null) {
            User user = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
            repayment.setUser(user);
        } else {
            // Alternative : prendre l'utilisateur du microloan
            repayment.setUser(loan.getUser());
        }
        Repayment saved = repaymentRepository.save(repayment);
        return toResponseDto(saved);
    }

    public RepaymentResponseDTO update(Long id, RepaymentRequestDTO dto) {
        Repayment repayment = repaymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Repayment not found"));

        updateEntity(repayment, dto);
        Repayment saved = repaymentRepository.save(repayment);
        return toResponseDto(saved);
    }

    public void delete(Long id) {
        if (!repaymentRepository.existsById(id)) {
            throw new RuntimeException("Repayment not found");
        }
        repaymentRepository.deleteById(id);
    }

    // Mapping simple (à améliorer avec MapStruct plus tard)
    private Repayment toEntity(RepaymentRequestDTO dto) {
        Repayment r = new Repayment();
        r.setAmount(dto.getAmount());
        r.setRepaymentDate(dto.getRepaymentDate());
        r.setStatus(dto.getStatus());
        // loan et user à charger via repository dans le controller/service
        return r;
    }

    private RepaymentResponseDTO toResponseDto(Repayment r) {
        RepaymentResponseDTO dto = new RepaymentResponseDTO();
        dto.setRepaymentId(r.getRepaymentId());
        dto.setAmount(r.getAmount());
        dto.setRepaymentDate(r.getRepaymentDate());
        dto.setStatus(r.getStatus());
        dto.setLoanId(r.getLoan() != null ? r.getLoan().getLoanId() : null);
        dto.setUserId(r.getUser() != null ? r.getUser().getUserId() : null); // supposant que User a getId()
        return dto;
    }

    private void updateEntity(Repayment r, RepaymentRequestDTO dto) {
        r.setAmount(dto.getAmount());
        r.setRepaymentDate(dto.getRepaymentDate());
        r.setStatus(dto.getStatus());
        // loan et user non modifiés ici (à gérer selon besoin)
    }
}