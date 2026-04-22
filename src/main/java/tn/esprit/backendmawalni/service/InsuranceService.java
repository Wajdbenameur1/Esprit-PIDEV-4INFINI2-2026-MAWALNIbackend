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
    private final EmailService        emailService;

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
        dto.setCancellationRequested(i.isCancellationRequested());
        dto.setRenewalRequested(i.isRenewalRequested());
        dto.setExpiryAlertSent(i.isExpiryAlertSent());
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

    // ── Client requests cancellation (sends request to admin) ────────────────
    public InsuranceResponseDTO requestCancellation(Long insuranceId, String userEmail) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        if (insurance.getUser() == null || !insurance.getUser().getEmail().equalsIgnoreCase(userEmail))
            throw new IllegalStateException("You are not authorized to cancel this policy.");
        if (!"ACTIVE".equals(insurance.getStatus().name()))
            throw new IllegalStateException("Only ACTIVE policies can be cancelled.");
        insurance.setCancellationRequested(true);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    // ── Client requests renewal at end date ───────────────────────────────────
    public InsuranceResponseDTO requestRenewal(Long insuranceId, String userEmail) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        if (insurance.getUser() == null || !insurance.getUser().getEmail().equalsIgnoreCase(userEmail))
            throw new IllegalStateException("You are not authorized to renew this policy.");
        insurance.setRenewalRequested(true);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    // ── Admin approves cancellation ───────────────────────────────────────────
    public InsuranceResponseDTO approveCancellation(Long insuranceId) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        insurance.setStatus(InsuranceStatus.CANCELLED);
        insurance.setCancellationRequested(false);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    // ── Admin refuses cancellation ────────────────────────────────────────────
    public InsuranceResponseDTO refuseCancellation(Long insuranceId) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        insurance.setCancellationRequested(false);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    // ── Admin approves renewal ────────────────────────────────────────────────
    public InsuranceResponseDTO approveRenewal(Long insuranceId) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        // Extend by same duration
        long months = java.time.temporal.ChronoUnit.MONTHS.between(insurance.getStartDate(), insurance.getEndDate());
        insurance.setStartDate(insurance.getEndDate());
        insurance.setEndDate(insurance.getEndDate().plusMonths(months));
        insurance.setStatus(InsuranceStatus.ACTIVE);
        insurance.setRenewalRequested(false);
        insurance.setExpiryAlertSent(false);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    // ── Admin refuses renewal ─────────────────────────────────────────────────
    public InsuranceResponseDTO refuseRenewal(Long insuranceId) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        insurance.setRenewalRequested(false);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    // ── Admin sends expiry alert email ────────────────────────────────────────
    public InsuranceResponseDTO markAlertSent(Long insuranceId) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        insurance.setExpiryAlertSent(true);
        return toResponseDto(insuranceRepository.save(insurance));
    }

    public void sendExpiryAlertEmail(Long insuranceId) {
        Insurance ins = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        if (ins.getUser() == null) return;
        emailService.sendInsuranceExpiryAlertEmail(
                ins.getUser().getEmail(),
                ins.getUser().getName() != null ? ins.getUser().getName() : "Client",
                insuranceId,
                ins.getType(),
                ins.getEndDate().toString(),
                ins.getCoverageAmount()
        );
    }

    // ── Annulation par le client (legacy — kept for compatibility) ────────────
    public InsuranceResponseDTO cancelByClient(Long insuranceId, String userEmail) {
        return requestCancellation(insuranceId, userEmail);
    }
}