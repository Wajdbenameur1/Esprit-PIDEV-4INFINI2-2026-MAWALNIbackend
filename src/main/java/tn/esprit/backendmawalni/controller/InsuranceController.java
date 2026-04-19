package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.InsuranceRequestDTO;
import tn.esprit.backendmawalni.dto.InsuranceResponseDTO;
import tn.esprit.backendmawalni.service.InsuranceContractService;
import tn.esprit.backendmawalni.service.InsuranceService;
import tn.esprit.backendmawalni.service.InsuranceRenewalScheduler;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/insurances")
@RequiredArgsConstructor
public class InsuranceController {

    private final InsuranceService         insuranceService;
    private final InsuranceContractService insuranceContractService;
    private final InsuranceRenewalScheduler renewalScheduler;

    // ── GET ALL ───────────────────────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<List<InsuranceResponseDTO>> getAllInsurances() {
        return ResponseEntity.ok(insuranceService.getAll());
    }

    // ── GET ONE ───────────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<InsuranceResponseDTO> getInsurance(@PathVariable Long id) {
        return ResponseEntity.ok(insuranceService.getById(id));
    }

    // ── CREATE (client — no userId needed, resolved from JWT) ─────────────────
    // Called by the Angular frontend during microloan plan confirmation
    @PostMapping("/my")
    public ResponseEntity<?> createForCurrentUser(@RequestBody InsuranceRequestDTO dto) {
        try {
            String email = currentEmail();
            InsuranceResponseDTO created = insuranceService.createForCurrentUser(dto, email);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── CREATE (admin — userId required in body) ──────────────────────────────
    @PostMapping
    public ResponseEntity<?> addInsurance(@RequestBody InsuranceRequestDTO dto) {
        try {
            return new ResponseEntity<>(insuranceService.create(dto), HttpStatus.CREATED);
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────
    @PutMapping("/{id}")
    public ResponseEntity<InsuranceResponseDTO> updateInsurance(
            @PathVariable Long id, @RequestBody InsuranceRequestDTO dto) {
        return ResponseEntity.ok(insuranceService.update(id, dto));
    }

    // ── DELETE ────────────────────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInsurance(@PathVariable Long id) {
        insuranceService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── GET contract PDF ──────────────────────────────────────────────────────
    @GetMapping("/{id}/contract")
    public ResponseEntity<?> downloadContract(@PathVariable Long id) {
        try {
            byte[] pdf = insuranceContractService.generateContract(id);
            String filename = "insurance-contract-INS-" + String.format("%06d", id) + ".pdf";
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(pdf);
        } catch (Exception ex) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Contract generation failed: " + ex.getMessage()));
        }
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? auth.getName() : null;
    }
    // ── Ajouter dans InsuranceController.java ────────────────────────────────────

    // GET /api/insurances/my — liste des assurances de l'utilisateur connecté
    @GetMapping("/my")
    public ResponseEntity<List<InsuranceResponseDTO>> getMyInsurances() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated())
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        String email = auth.getName();
        return ResponseEntity.ok(insuranceService.getByUserEmail(email));
    }
    // ── Ajouter dans InsuranceController.java ────────────────────────────────────

    // ── PATCH cancel (client request) ────────────────────────────────────────
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<?> cancelInsurance(@PathVariable Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth != null ? auth.getName() : null;
        try {
            InsuranceResponseDTO updated = insuranceService.requestCancellation(id, email);
            return ResponseEntity.ok(updated);
        } catch (IllegalStateException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("message", ex.getMessage()));
        }
    }

    // ── GET cancellation penalty preview (before client confirms) ─────────────
    @GetMapping("/{id}/cancellation-preview")
    public ResponseEntity<?> cancellationPreview(@PathVariable Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth != null ? auth.getName() : null;
        try {
            return ResponseEntity.ok(insuranceService.previewCancellationPenalty(id, email));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── PATCH renewal request (client) ────────────────────────────────────────
    @PatchMapping("/{id}/request-renewal")
    public ResponseEntity<?> requestRenewal(@PathVariable Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth != null ? auth.getName() : null;
        try {
            return ResponseEntity.ok(insuranceService.requestRenewal(id, email));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── GET renewal preview (client — shows new period before requesting) ─────
    @GetMapping("/{id}/renewal-preview")
    public ResponseEntity<?> renewalPreview(@PathVariable Long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth != null ? auth.getName() : null;
        try {
            return ResponseEntity.ok(insuranceService.previewRenewal(id, email));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── PATCH admin approve/refuse cancellation ───────────────────────────────
    @PatchMapping("/{id}/approve-cancellation")
    public ResponseEntity<?> approveCancellation(@PathVariable Long id) {
        try { return ResponseEntity.ok(insuranceService.approveCancellation(id)); }
        catch (Exception ex) { return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage())); }
    }

    @PatchMapping("/{id}/refuse-cancellation")
    public ResponseEntity<?> refuseCancellation(@PathVariable Long id) {
        try { return ResponseEntity.ok(insuranceService.refuseCancellation(id)); }
        catch (Exception ex) { return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage())); }
    }

    // ── PATCH admin approve/refuse renewal ────────────────────────────────────
    @PatchMapping("/{id}/approve-renewal")
    public ResponseEntity<?> approveRenewal(@PathVariable Long id) {
        try { return ResponseEntity.ok(insuranceService.approveRenewal(id)); }
        catch (Exception ex) { return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage())); }
    }

    @PatchMapping("/{id}/refuse-renewal")
    public ResponseEntity<?> refuseRenewal(@PathVariable Long id) {
        try { return ResponseEntity.ok(insuranceService.refuseRenewal(id)); }
        catch (Exception ex) { return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage())); }
    }

    // ── POST admin send expiry alert email ────────────────────────────────────
    @PostMapping("/{id}/send-expiry-alert")
    public ResponseEntity<?> sendExpiryAlert(@PathVariable Long id) {
        try {
            InsuranceResponseDTO ins = insuranceService.getById(id);
            // Get user info for email
            insuranceService.markAlertSent(id);
            // Send email via service
            insuranceService.sendExpiryAlertEmail(id);
            return ResponseEntity.ok(Map.of("message", "Expiry alert sent to client."));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── POST test renewal reminders (admin/testing) ───────────────────────────
    @PostMapping("/test-renewal-reminders")
    public ResponseEntity<?> testRenewalReminders() {
        try {
            renewalScheduler.runNow();
            return ResponseEntity.ok(Map.of("message", "Renewal reminder emails triggered."));
        } catch (Exception ex) {
            return ResponseEntity.internalServerError().body(Map.of("message", ex.getMessage()));
        }
    }
}