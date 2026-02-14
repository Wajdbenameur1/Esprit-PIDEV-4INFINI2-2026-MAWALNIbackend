package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.Repository.MicroloanRepository;
import tn.esprit.backendmawalni.dto.MicroloanRequestDTO;
import tn.esprit.backendmawalni.dto.MicroloanResponseDTO;
import tn.esprit.backendmawalni.entities.Microloan;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MicroloanService {

    private final MicroloanRepository microloanRepository;

    public List<MicroloanResponseDTO> getAll() {
        return microloanRepository.findAll().stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    public MicroloanResponseDTO getById(Long id) {
        return microloanRepository.findById(id)
                .map(this::toResponseDto)
                .orElseThrow(() -> new RuntimeException("Microloan not found with id: " + id));
    }

    public MicroloanResponseDTO create(MicroloanRequestDTO dto) {
        Microloan microloan = toEntity(dto);
        Microloan saved = microloanRepository.save(microloan);
        return toResponseDto(saved);
    }

    public MicroloanResponseDTO update(Long id, MicroloanRequestDTO dto) {
        Microloan microloan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found with id: " + id));

        updateEntity(microloan, dto);
        Microloan saved = microloanRepository.save(microloan);
        return toResponseDto(saved);
    }

    public void delete(Long id) {
        if (!microloanRepository.existsById(id)) {
            throw new RuntimeException("Microloan not found with id: " + id);
        }
        microloanRepository.deleteById(id);
    }

    // ────────────────────────────────────────────────
    // Mapping manuel simple (à remplacer par MapStruct plus tard si besoin)
    // ────────────────────────────────────────────────

    private Microloan toEntity(MicroloanRequestDTO dto) {
        Microloan m = new Microloan();
        m.setAmount(dto.getAmount());
        m.setInterestRate(dto.getInterestRate());
        m.setRequestDate(dto.getRequestDate());
        m.setStatus(dto.getStatus());
        // user, project, insurance → à charger via repository dans le contrôleur ou ici
        // (exemple : m.setUser(userRepository.findById(dto.getUserId()).orElseThrow(...)))
        return m;
    }

    private MicroloanResponseDTO toResponseDto(Microloan m) {
        MicroloanResponseDTO dto = new MicroloanResponseDTO();
        dto.setLoanId(m.getLoanId());
        dto.setAmount(m.getAmount());
        dto.setInterestRate(m.getInterestRate());
        dto.setRequestDate(m.getRequestDate());
        dto.setStatus(m.getStatus());
        dto.setUserId(m.getUser() != null ? m.getUser().getUserId() : null);
        dto.setProjectId(m.getProject() != null ? m.getProject().getProjectId() : null);
        dto.setInsuranceId(m.getInsurance() != null ? m.getInsurance().getInsuranceId() : null);
        return dto;
    }

    private void updateEntity(Microloan m, MicroloanRequestDTO dto) {
        m.setAmount(dto.getAmount());
        m.setInterestRate(dto.getInterestRate());
        m.setRequestDate(dto.getRequestDate());
        m.setStatus(dto.getStatus());
        // Les relations (user, project, insurance) ne sont généralement PAS modifiées via update
        // Si besoin → créer endpoint spécifique ou logique métier séparée
    }
}