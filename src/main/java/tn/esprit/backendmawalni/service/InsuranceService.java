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
import tn.esprit.backendmawalni.repository.RepaymentRepository;
import tn.esprit.backendmawalni.repository.RepaymentScheduleRowRepository;
import tn.esprit.backendmawalni.entities.Repayment;
import tn.esprit.backendmawalni.entities.RepaymentScheduleRow;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InsuranceService {

    private final InsuranceRepository             insuranceRepository;
    private final UserRepository                  userRepository;
    private final EmailService                    emailService;
    private final RepaymentRepository             repaymentRepository;
    private final RepaymentScheduleRowRepository  scheduleRepository;
    private final NotificationService             notificationService;
    private final SystemConfigService             configService;

    @PersistenceContext
    private EntityManager entityManager;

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

        // Auto-compute status: if endDate < today → EXPIRED regardless of stored value
        InsuranceStatus effectiveStatus = i.getStatus();
        if (effectiveStatus == InsuranceStatus.ACTIVE
                && i.getEndDate() != null
                && i.getEndDate().isBefore(java.time.LocalDate.now())) {
            effectiveStatus = InsuranceStatus.EXPIRED;
        }
        dto.setStatus(effectiveStatus);
        dto.setMicroloanId(i.getMicroloan() != null ? i.getMicroloan().getLoanId() : null);
        dto.setUserId(i.getUser()     != null ? i.getUser().getUserId()            : null);
        dto.setCancellationRequested(i.isCancellationRequested());
        dto.setRenewalRequested(i.isRenewalRequested());
        dto.setExpiryAlertSent(i.isExpiryAlertSent());
        dto.setCancellationPenalty(i.getCancellationPenalty() != null ? i.getCancellationPenalty() : 0.0);
        dto.setPaidPremiumsLost(i.getPaidPremiumsLost() != null ? i.getPaidPremiumsLost() : 0.0);
        // Loan end date for frontend renewal logic
        if (i.getMicroloan() != null && i.getMicroloan().getRequestDate() != null
                && i.getMicroloan().getDurationMonths() != null) {
            dto.setLoanEndDate(i.getMicroloan().getRequestDate()
                    .plusMonths(i.getMicroloan().getDurationMonths()).toString());
        }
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

        // ── Calculate early cancellation penalty ──────────────────────────────
        java.time.LocalDate today     = java.time.LocalDate.now();
        java.time.LocalDate startDate = insurance.getStartDate();
        java.time.LocalDate endDate   = insurance.getEndDate();
        double monthlyPremium         = insurance.getPremium() != null ? insurance.getPremium() : 0.0;

        // Months elapsed since start (premiums already paid)
        long monthsElapsed  = Math.max(0, java.time.temporal.ChronoUnit.MONTHS.between(startDate, today));
        // Months remaining until end
        long monthsRemaining = Math.max(0, java.time.temporal.ChronoUnit.MONTHS.between(today, endDate));
        // Total policy duration in months
        long totalMonths    = Math.max(1, java.time.temporal.ChronoUnit.MONTHS.between(startDate, endDate));

        double penalty        = 0.0;
        double paidLost       = 0.0;
        boolean earlyCancel   = totalMonths < 12 || monthsElapsed < 12;

        if (earlyCancel) {
            // Penalty = configurable % of remaining premiums
            double cancelRate = configService.getDouble(SystemConfigService.INSURANCE_CANCEL_RATE) / 100.0;
            double remainingPremiums = monthsRemaining * monthlyPremium;
            penalty  = Math.round(remainingPremiums * cancelRate * 100.0) / 100.0;
            // Premiums already paid are forfeited (no refund)
            paidLost = Math.round(monthsElapsed * monthlyPremium * 100.0) / 100.0;
        }

        insurance.setCancellationPenalty(penalty);
        insurance.setPaidPremiumsLost(paidLost);
        insurance.setCancellationRequested(true);
        InsuranceResponseDTO result = toResponseDto(insuranceRepository.save(insurance));

        // ── Notify all admins via WebSocket ───────────────────────────────────
        String clientName = insurance.getUser() != null && insurance.getUser().getName() != null
                ? insurance.getUser().getName() : userEmail;
        notificationService.notifyAdminInsuranceCancellationRequested(insuranceId, clientName);

        return result;
    }

    // ── Preview cancellation penalty (before client confirms) ─────────────────
    public java.util.Map<String, Object> previewCancellationPenalty(Long insuranceId, String userEmail) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        if (insurance.getUser() == null || !insurance.getUser().getEmail().equalsIgnoreCase(userEmail))
            throw new IllegalStateException("Access denied.");

        java.time.LocalDate today        = java.time.LocalDate.now();
        java.time.LocalDate startDate    = insurance.getStartDate();
        java.time.LocalDate endDate      = insurance.getEndDate();
        double monthlyPremium            = insurance.getPremium() != null ? insurance.getPremium() : 0.0;

        long monthsElapsed   = Math.max(0, java.time.temporal.ChronoUnit.MONTHS.between(startDate, today));
        long monthsRemaining = Math.max(0, java.time.temporal.ChronoUnit.MONTHS.between(today, endDate));
        long totalMonths     = Math.max(1, java.time.temporal.ChronoUnit.MONTHS.between(startDate, endDate));
        boolean earlyCancel  = totalMonths < 12 || monthsElapsed < 12;

        double remainingPremiums = monthsRemaining * monthlyPremium;
        double cancelRate        = configService.getDouble(SystemConfigService.INSURANCE_CANCEL_RATE) / 100.0;
        double penalty           = earlyCancel ? Math.round(remainingPremiums * cancelRate * 100.0) / 100.0 : 0.0;
        double paidLost          = earlyCancel ? Math.round(monthsElapsed * monthlyPremium * 100.0) / 100.0 : 0.0;

        java.util.Map<String, Object> preview = new java.util.LinkedHashMap<>();
        preview.put("earlyCancel",        earlyCancel);
        preview.put("monthsElapsed",      monthsElapsed);
        preview.put("monthsRemaining",    monthsRemaining);
        preview.put("monthlyPremium",     monthlyPremium);
        preview.put("paidPremiumsLost",   paidLost);
        preview.put("remainingPremiums",  remainingPremiums);
        preview.put("penaltyRate",        earlyCancel ? configService.getDouble(SystemConfigService.INSURANCE_CANCEL_RATE) : 0.0);
        preview.put("cancellationPenalty", penalty);
        preview.put("totalCost",          Math.round((penalty + paidLost) * 100.0) / 100.0);
        return preview;
    }

    // ── Client requests renewal at end date ───────────────────────────────────
    public InsuranceResponseDTO requestRenewal(Long insuranceId, String userEmail) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        if (insurance.getUser() == null || !insurance.getUser().getEmail().equalsIgnoreCase(userEmail))
            throw new IllegalStateException("You are not authorized to renew this policy.");

        // Block only if the linked loan has already fully ended (loan end < today)
        if (insurance.getMicroloan() != null && insurance.getMicroloan().getRequestDate() != null
                && insurance.getMicroloan().getDurationMonths() != null) {
            java.time.LocalDate loanEnd = insurance.getMicroloan().getRequestDate()
                    .plusMonths(insurance.getMicroloan().getDurationMonths());
            if (loanEnd.isBefore(java.time.LocalDate.now())) {
                throw new IllegalStateException(
                        "Renewal not possible — the linked loan ended on " + loanEnd + ".");
            }
        }

        insurance.setRenewalRequested(true);
        InsuranceResponseDTO result = toResponseDto(insuranceRepository.save(insurance));

        // ── Notify all admins via WebSocket ───────────────────────────────────
        String clientName = insurance.getUser() != null && insurance.getUser().getName() != null
                ? insurance.getUser().getName() : userEmail;
        notificationService.notifyAdminInsuranceRenewalRequested(insuranceId, clientName);

        return result;
    }

    // ── Preview renewal period (before client requests) ───────────────────────
    public java.util.Map<String, Object> previewRenewal(Long insuranceId, String userEmail) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));
        if (insurance.getUser() == null || !insurance.getUser().getEmail().equalsIgnoreCase(userEmail))
            throw new IllegalStateException("Access denied.");

        java.time.LocalDate newStart = insurance.getEndDate();
        java.time.LocalDate loanEnd  = null;
        Integer loanDurationMonths   = null;

        if (insurance.getMicroloan() != null && insurance.getMicroloan().getRequestDate() != null
                && insurance.getMicroloan().getDurationMonths() != null) {
            loanDurationMonths = insurance.getMicroloan().getDurationMonths();
            loanEnd = insurance.getMicroloan().getRequestDate().plusMonths(loanDurationMonths);
        }

        java.time.LocalDate newEnd;
        String renewalType;

        if (loanEnd == null || !newStart.isBefore(loanEnd)) {
            newEnd = newStart.plusYears(1);
            renewalType = "default-1-year";
        } else {
            long remainingMonths = java.time.temporal.ChronoUnit.MONTHS.between(newStart, loanEnd);
            if (loanDurationMonths < 12) {
                newEnd = loanEnd;
                renewalType = "full-loan-period";
            } else if (remainingMonths <= 12) {
                newEnd = loanEnd;
                renewalType = "remaining-period";
            } else {
                newEnd = newStart.plusYears(1);
                renewalType = "1-year-slice";
            }
        }

        long newDuration = java.time.temporal.ChronoUnit.MONTHS.between(newStart, newEnd);
        boolean canRenew = loanEnd == null || loanEnd.isAfter(java.time.LocalDate.now());

        java.util.Map<String, Object> preview = new java.util.LinkedHashMap<>();
        preview.put("canRenew",        canRenew);
        preview.put("newStartDate",    newStart.toString());
        preview.put("newEndDate",      newEnd.toString());
        preview.put("durationMonths",  newDuration);
        preview.put("renewalType",     renewalType);
        preview.put("loanEndDate",     loanEnd != null ? loanEnd.toString() : null);
        preview.put("monthlyPremium",  insurance.getPremium());
        return preview;
    }

    // ── Admin approves cancellation ───────────────────────────────────────────
    public InsuranceResponseDTO approveCancellation(Long insuranceId) {
        Insurance insurance = insuranceRepository.findById(insuranceId)
                .orElseThrow(() -> new RuntimeException("Insurance not found: " + insuranceId));

        double penalty = insurance.getCancellationPenalty() != null ? insurance.getCancellationPenalty() : 0.0;

        if (insurance.getMicroloan() != null) {
            // Find all paid instalment months for this loan
            java.util.Set<Integer> paidMonths = repaymentRepository
                    .findByLoan_LoanId(insurance.getMicroloan().getLoanId())
                    .stream()
                    .filter(r -> "PAID".equals(r.getStatus()) || "PENDING_VERIFICATION".equals(r.getStatus()))
                    .map(Repayment::getInstalmentMonth)
                    .collect(java.util.stream.Collectors.toSet());

            java.util.List<RepaymentScheduleRow> unpaidRows = scheduleRepository
                    .findByMicroloanOrderByMonthAsc(insurance.getMicroloan())
                    .stream()
                    .filter(row -> !paidMonths.contains(row.getMonth()))
                    .collect(java.util.stream.Collectors.toList());

            boolean penaltyApplied = false;
            for (RepaymentScheduleRow row : unpaidRows) {
                double oldInsurance = row.getInsurancePremium() != null ? row.getInsurancePremium() : 0.0;

                // Add cancellation penalty to the FIRST unpaid row only
                double charge = 0.0;
                if (!penaltyApplied && penalty > 0) {
                    charge = Math.round(penalty * 100.0) / 100.0;
                    row.setCancellationPenaltyCharge(charge);
                    penaltyApplied = true;
                    System.out.println("[InsuranceCancellation] Penalty " + charge +
                            " TND added to loan " + insurance.getMicroloan().getLoanId() +
                            " month " + row.getMonth());
                }

                // Remove insurance premium from all future unpaid rows
                row.setInsurancePremium(0.0);

                // Recalculate total: principal + interest + cancellationCharge (no more insurance)
                double newTotal = Math.round((row.getPrincipal() + row.getInterest() + charge) * 100.0) / 100.0;
                row.setTotal(newTotal);

                scheduleRepository.save(row);
            }
        }

        insurance.setStatus(InsuranceStatus.CANCELLED);
        insurance.setCancellationRequested(false);
        InsuranceResponseDTO result = toResponseDto(insuranceRepository.save(insurance));

        // ── Notify client via WebSocket ───────────────────────────────────────
        if (insurance.getUser() != null) {
            notificationService.notifyInsuranceCancelled(
                    insurance.getUser().getUserId(), insuranceId);
        }

        return result;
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

        java.time.LocalDate newStart = insurance.getEndDate();
        java.time.LocalDate loanEnd  = null;

        // Get loan end date from linked microloan
        if (insurance.getMicroloan() != null && insurance.getMicroloan().getRequestDate() != null
                && insurance.getMicroloan().getDurationMonths() != null) {
            loanEnd = insurance.getMicroloan().getRequestDate()
                    .plusMonths(insurance.getMicroloan().getDurationMonths());
        }

        java.time.LocalDate newEnd;

        if (loanEnd == null || !newStart.isBefore(loanEnd)) {
            // No linked loan or already past loan end — extend 1 year by default
            newEnd = newStart.plusYears(1);
        } else {
            long loanDurationMonths = insurance.getMicroloan().getDurationMonths();
            long remainingMonths    = java.time.temporal.ChronoUnit.MONTHS.between(newStart, loanEnd);

            if (loanDurationMonths < 12) {
                // Short loan: cover the entire remaining period
                newEnd = loanEnd;
            } else if (remainingMonths <= 12) {
                // Less than 1 year left on the loan → cover the rest
                newEnd = loanEnd;
            } else {
                // More than 1 year left → renew for exactly 1 year
                newEnd = newStart.plusYears(1);
            }
        }

        insurance.setStartDate(newStart);
        insurance.setEndDate(newEnd);
        insurance.setStatus(InsuranceStatus.ACTIVE);
        insurance.setRenewalRequested(false);
        insurance.setExpiryAlertSent(false);

        long newDurationMonths = java.time.temporal.ChronoUnit.MONTHS.between(newStart, newEnd);
        System.out.println("[InsuranceRenewal] INS-" + insuranceId +
                " renewed: " + newStart + " → " + newEnd +
                " (" + newDurationMonths + " months)");

        Insurance saved = insuranceRepository.save(insurance);

        // ── Notify client via WebSocket ───────────────────────────────────────
        if (insurance.getUser() != null) {
            notificationService.notifyInsuranceRenewalApproved(
                    insurance.getUser().getUserId(), insuranceId, newEnd.toString());
        }

        // Send renewal approved email to client
        if (insurance.getUser() != null && insurance.getUser().getEmail() != null) {
            String email  = insurance.getUser().getEmail();
            String name   = insurance.getUser().getName() != null ? insurance.getUser().getName() : "Client";
            emailService.sendInsuranceRenewalApprovedEmail(
                    email, name,
                    insuranceId,
                    insurance.getType(),
                    newStart.toString(),
                    newEnd.toString(),
                    newDurationMonths,
                    insurance.getPremium() != null ? insurance.getPremium() : 0.0);
        }

        return toResponseDto(saved);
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

    // ── Auto-expire: native SQL to bypass all JPA caching ────────────────────
    @org.springframework.transaction.annotation.Transactional
    public int expireOverduePolicies() {
        int count = entityManager.createNativeQuery(
                        "UPDATE insurance SET status = 'EXPIRED' " +
                                "WHERE status = 'ACTIVE' AND end_date < CURDATE() AND renewal_requested = 0")
                .executeUpdate();
        entityManager.flush();
        System.out.println("[InsuranceExpiry] Native SQL: " + count + " policies set to EXPIRED");
        return count;
    }
}