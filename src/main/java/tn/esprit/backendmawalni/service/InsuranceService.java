package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.InsuranceRepository;
import tn.esprit.backendmawalni.dto.InsuranceRequestDTO;
import tn.esprit.backendmawalni.dto.InsuranceResponseDTO;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InsuranceService {

    private final InsuranceRepository insuranceRepository;
    private final UserRepository userRepository;
    public List<InsuranceResponseDTO> getAll() {
        return insuranceRepository.findAll().stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    public InsuranceResponseDTO getById(Long id) {
        return insuranceRepository.findById(id)
                .map(this::toResponseDto)
                .orElseThrow(() -> new RuntimeException("Insurance not found with id: " + id));
    }

    public InsuranceResponseDTO create(InsuranceRequestDTO dto) {
        if (dto.getUserId() == null) {
            throw new IllegalArgumentException("userId est obligatoire");
        }

        Insurance insurance = toEntity(dto);
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable : " + dto.getUserId()));

        insurance.setUser(user);
        Insurance saved = insuranceRepository.save(insurance);
        return toResponseDto(saved);

    }

    public InsuranceResponseDTO update(Long id, InsuranceRequestDTO dto) {
        Insurance insurance = insuranceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Insurance not found with id: " + id));

        updateEntity(insurance, dto);
        Insurance saved = insuranceRepository.save(insurance);
        return toResponseDto(saved);
    }

    public void delete(Long id) {
        if (!insuranceRepository.existsById(id)) {
            throw new RuntimeException("Insurance not found with id: " + id);
        }
        insuranceRepository.deleteById(id);
    }

    // ────────────────────────────────────────────────
    // Mapping manuel simple
    // ────────────────────────────────────────────────

    private Insurance toEntity(InsuranceRequestDTO dto) {
        Insurance i = new Insurance();
        i.setType(dto.getType());
        i.setCoverageAmount(dto.getCoverageAmount());
        i.setPremium(dto.getPremium());
        i.setStartDate(dto.getStartDate());
        i.setEndDate(dto.getEndDate());
        i.setStatus(dto.getStatus());
        // microloan et user → à charger via repository (exemple plus bas)
        return i;
    }

    private InsuranceResponseDTO toResponseDto(Insurance i) {
        InsuranceResponseDTO dto = new InsuranceResponseDTO();
        dto.setInsuranceId(i.getInsuranceId());
        dto.setType(i.getType());
        dto.setCoverageAmount(i.getCoverageAmount());
        dto.setPremium(i.getPremium());
        dto.setStartDate(i.getStartDate());
        dto.setEndDate(i.getEndDate());
        dto.setStatus(i.getStatus());
        dto.setMicroloanId(i.getMicroloan() != null ? i.getMicroloan().getLoanId() : null);
        dto.setUserId(i.getUser() != null ? i.getUser().getUserId(): null);
        return dto;
    }

    private void updateEntity(Insurance i, InsuranceRequestDTO dto) {
        i.setType(dto.getType());
        i.setCoverageAmount(dto.getCoverageAmount());
        i.setPremium(dto.getPremium());
        i.setStartDate(dto.getStartDate());
        i.setEndDate(dto.getEndDate());
        i.setStatus(dto.getStatus());
        // Les relations (microloan, user) ne sont généralement PAS modifiées via update
    }
}