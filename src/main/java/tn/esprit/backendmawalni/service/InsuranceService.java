package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.InsuranceStatus;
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
    private final UserRepository      userRepository;

    public List<InsuranceResponseDTO> getAll() {
        return insuranceRepository.findAll().stream()
                .map(this::toResponseDto).collect(Collectors.toList());
    }

    public InsuranceResponseDTO getById(Long id) {
        return insuranceRepository.findById(id)
                .map(this::toResponseDto)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + id));
    }

    // ── Create : user resolved from security context (no userId in body needed) ─
    public InsuranceResponseDTO createForCurrentUser(InsuranceRequestDTO dto, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found: " + userEmail));
        Insurance insurance = toEntity(dto);
        insurance.setUser(user);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    // ── Create : admin provides userId explicitly ─────────────────────────────
    public InsuranceResponseDTO create(InsuranceRequestDTO dto) {
        if (dto.getUserId() == null)
            throw new IllegalArgumentException("userId is required.");
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found: " + dto.getUserId()));
        Insurance insurance = toEntity(dto);
        insurance.setUser(user);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    public InsuranceResponseDTO update(Long id, InsuranceRequestDTO dto) {
        Insurance insurance = insuranceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + id));
        updateEntity(insurance, dto);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    public void delete(Long id) {
        if (!insuranceRepository.existsById(id))
            throw new RuntimeException("Insurance not found: " + id);
        insuranceRepository.deleteById(id);
    }

    // ── Mappings ──────────────────────────────────────────────────────────────
    private Insurance toEntity(InsuranceRequestDTO dto) {
        Insurance i = new Insurance();
        i.setType(dto.getType());
        i.setCoverageAmount(dto.getCoverageAmount());
        i.setPremium(dto.getPremium());
        i.setStartDate(dto.getStartDate());
        i.setEndDate(dto.getEndDate());
        i.setStatus(dto.getStatus());
        return i;
    }

    public InsuranceResponseDTO toResponseDto(Insurance i) {
        InsuranceResponseDTO dto = new InsuranceResponseDTO();
        dto.setInsuranceId(i.getInsuranceId());
        dto.setType(i.getType());
        dto.setCoverageAmount(i.getCoverageAmount());
        dto.setPremium(i.getPremium());
        dto.setStartDate(i.getStartDate());
        dto.setEndDate(i.getEndDate());
        dto.setStatus(i.getStatus());
        dto.setMicroloanId(i.getMicroloan() != null ? i.getMicroloan().getLoanId() : null);
        dto.setUserId(i.getUser()     != null ? i.getUser().getUserId()            : null);
        return dto;
    }

    private void updateEntity(Insurance i, InsuranceRequestDTO dto) {
        if (dto.getType()           != null) i.setType(dto.getType());
        if (dto.getCoverageAmount() != null) i.setCoverageAmount(dto.getCoverageAmount());
        if (dto.getPremium()        != null) i.setPremium(dto.getPremium());
        if (dto.getStartDate()      != null) i.setStartDate(dto.getStartDate());
        if (dto.getEndDate()        != null) i.setEndDate(dto.getEndDate());
        if (dto.getStatus()         != null) i.setStatus(dto.getStatus());
    }
    // ── Ajouter dans InsuranceService.java ───────────────────────────────────────

    // Liste des assurances d'un utilisateur via son email (depuis JWT)
    public List<InsuranceResponseDTO> getByUserEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));
        return insuranceRepository.findByUser(user).stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }
    // ── Ajouter dans InsuranceService.java ───────────────────────────────────────

    // Annulation par le client : vérifie que la police appartient bien à l'utilisateur
    public InsuranceResponseDTO cancelByClient(Long insuranceId, String userEmail) {

        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));

        // Vérifier que la police appartient à l'utilisateur connecté
        if (insurance.getUser() == null ||
                !insurance.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new IllegalStateException("You are not authorized to cancel this policy.");
        }

        // Vérifier que la police est encore active
        if (!"ACTIVE".equals(insurance.getStatus().name())) {
            throw new IllegalStateException(
                    "This policy cannot be cancelled — current status: " + insurance.getStatus());
        }

        insurance.setStatus(InsuranceStatus.CANCELLED);
        return toResponseDto(insuranceRepository.save(insurance));
    }
}