// tn.esprit.backendmawalni.controller/MicroloanController.java
package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.MicroloanRequestDTO;
import tn.esprit.backendmawalni.dto.MicroloanResponseDTO;
import tn.esprit.backendmawalni.dto.RepaymentScheduleRowDTO;
import tn.esprit.backendmawalni.dto.SaveRepaymentPlanDTO;
import tn.esprit.backendmawalni.service.MicroloanContractService;
import tn.esprit.backendmawalni.service.MicroloanService;
import tn.esprit.backendmawalni.service.RepaymentReminderScheduler;
import tn.esprit.backendmawalni.service.TmmService;
import tn.esprit.backendmawalni.service.InsurancePricingService;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/microloans")
@RequiredArgsConstructor
public class MicroloanController {

    private final MicroloanService         microloanService;
    private final MicroloanContractService contractService;
    private final TmmService               tmmService;
    private final RepaymentReminderScheduler reminderScheduler;
    private final InsurancePricingService  insurancePricingService;
    private final UserRepository           userRepository;

    // ── POST /api/microloans/test-reminders (admin only — for testing) ────────
    @PostMapping("/test-reminders")
    public ResponseEntity<?> testReminders() {
        try {
            reminderScheduler.runDailyReminders();
            return ResponseEntity.ok(Map.of("message", "Reminder emails triggered successfully. Check logs and inboxes."));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("message", "Error: " + e.getMessage()));
        }
    }

    // ── GET /api/microloans/tmm ───────────────────────────────────────────────
    @GetMapping("/tmm")
    public ResponseEntity<?> getCurrentTmm() {
        try {
            Double tmm = tmmService.getCurrentTmm();
            return ResponseEntity.ok(Map.of("tmm", tmm, "source", "live"));
        } catch (Exception e) {
            Double cached = tmmService.getCachedTmm();
            if (cached != null) {
                return ResponseEntity.ok(Map.of("tmm", cached, "source", "cached"));
            }
            // Fallback: last known TMM tunisien (BCT publishes ~8% range)
            return ResponseEntity.ok(Map.of("tmm", 8.0, "source", "fallback",
                    "warning", "Live fetch failed — using fallback value. Please verify manually."));
        }
    }

    @GetMapping
    public ResponseEntity<List<MicroloanResponseDTO>> getAllMicroloans() {
        return ResponseEntity.ok(microloanService.getAll());
    }

    @GetMapping("/my")
    public ResponseEntity<?> getMyLoans() {
        String email = currentEmail();
        if (email == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Authentication required."));

        return ResponseEntity.ok(microloanService.getByUserEmail(email));
    }

    /** GET /api/microloans/my/overdue-locked
     *  Returns { locked: true } if the client has a DISBURSED loan that ended
     *  more than 1 month ago with unpaid instalments. */
    @GetMapping("/my/overdue-locked")
    public ResponseEntity<?> isOverdueLocked() {
        String email = currentEmail();
        if (email == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        return ResponseEntity.ok(Map.of("locked", microloanService.isOverdueLocked(email)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MicroloanResponseDTO> getMicroloan(@PathVariable Long id) {
        return ResponseEntity.ok(microloanService.getById(id));
    }

    // Main endpoint used by Angular to submit a loan request
    @PostMapping("/request")
    public ResponseEntity<?> submitRequest(@RequestBody MicroloanRequestDTO dto) {
        try {
            String email = currentEmail();
            if (email == null)
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Authentication required."));

            System.out.println("📥 New microloan request received - ProjectId: "
                    + dto.getProjectId() + " | Amount: " + dto.getAmount());

            MicroloanResponseDTO created = microloanService.submitRequest(dto, email);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", ex.getMessage()));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // CLIENT — Update own microloan (only if PENDING)
    // ══════════════════════════════════════════════════════════════════════════
    @PutMapping("/{id}/my")
    public ResponseEntity<?> updateMyLoan(@PathVariable Long id,
                                          @RequestBody MicroloanRequestDTO dto) {
        try {
            String email = currentEmail();
            if (email == null)
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Authentication required."));

            MicroloanResponseDTO updated = microloanService.updateMyLoan(id, dto, email);
            return ResponseEntity.ok(updated);
        } catch (IllegalStateException ex) {
            // Loan is not PENDING
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", ex.getMessage()));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // CLIENT — Delete own microloan (only if PENDING)
    // ══════════════════════════════════════════════════════════════════════════
    @DeleteMapping("/{id}/my")
    public ResponseEntity<?> deleteMyLoan(@PathVariable Long id) {
        try {
            String email = currentEmail();
            if (email == null)
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Authentication required."));

            microloanService.deleteMyLoan(id, email);
            return ResponseEntity.noContent().build();
        } catch (IllegalStateException ex) {
            // Loan is not PENDING
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", ex.getMessage()));
        }
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<?> approveLoan(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        try {
            Double mdtRate       = Double.parseDouble(body.get("mdtRate").toString());
            Integer durationMonths = Integer.parseInt(body.get("durationMonths").toString());
            return ResponseEntity.ok(microloanService.approveLoan(id, mdtRate, durationMonths));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // GET /api/microloans/{id}/loan-context — returns existing loan info for admin approve modal
    @GetMapping("/{id}/loan-context")
    public ResponseEntity<?> getLoanContext(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(microloanService.getLoanContext(id));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // GET /api/microloans/{id}/insurance-pricing — estimates premium rate via DSO4 model
    @GetMapping("/{id}/insurance-pricing")
    public ResponseEntity<?> getInsurancePricing(@PathVariable Long id) {
        try {
            String email = currentEmail();
            User user = email != null
                    ? userRepository.findByEmail(email).orElse(null)
                    : null;

            var loan = microloanService.getById(id);

            InsurancePricingService.InsuranceProfile profile = new InsurancePricingService.InsuranceProfile();
            profile.loanAmount     = loan.getAmount();
            profile.durationMonths = loan.getDurationMonths() != null ? loan.getDurationMonths() : 12;
            profile.interestRate   = loan.getInterestRate() != null ? loan.getInterestRate() : 10.0;

            if (user != null) {
                profile.salary           = user.getSalary() != null ? user.getSalary() : 0;
                profile.isMarried        = user.getMaritalStatus() != null
                        && user.getMaritalStatus().name().equals("MARRIED");
                profile.numberOfChildren = user.getNumberOfChildren() != null ? user.getNumberOfChildren() : 0;
                profile.isOwner          = user.getHousingStatus() != null
                        && user.getHousingStatus().name().equals("OWNER");
                // Default age 35 (no birthDate field on User)
                profile.age = 35;
            } else {
                profile.salary = 0; profile.age = 35;
            }
            profile.avgDebtRatio = profile.salary > 0
                    ? (profile.loanAmount / profile.durationMonths) / profile.salary
                    : 0.35;

            InsurancePricingService.PricingResult result = insurancePricingService.price(profile);
            return ResponseEntity.ok(result);
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<?> rejectLoan(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(microloanService.rejectLoan(id));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @PutMapping("/{id}/confirm-plan")
    public ResponseEntity<?> confirmPlan(@PathVariable Long id, @RequestBody MicroloanRequestDTO dto) {
        try {
            return ResponseEntity.ok(microloanService.confirmPlan(id, dto));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // REPAYMENT PLAN — Save the pre-computed amortisation schedule
    //   POST /api/microloans/{id}/repayment-plan
    // ══════════════════════════════════════════════════════════════════════════
    @PostMapping("/{id}/repayment-plan")
    public ResponseEntity<?> saveRepaymentPlan(@PathVariable Long id,
                                               @RequestBody SaveRepaymentPlanDTO dto) {
        try {
            return ResponseEntity.ok(microloanService.saveRepaymentPlan(id, dto));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("message", ex.getMessage()));
        }
    }

    // GET /api/microloans/{id}/repayment-plan
    @GetMapping("/{id}/repayment-plan")
    public ResponseEntity<?> getRepaymentPlan(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(microloanService.getRepaymentPlan(id));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // GET /api/microloans/{id}/repayment-plan/exists  (used by Angular to decide whether to show the table)
    @GetMapping("/{id}/repayment-plan/exists")
    public ResponseEntity<Map<String, Boolean>> hasPlan(@PathVariable Long id) {
        return ResponseEntity.ok(Map.of("exists", microloanService.hasSavedPlan(id)));
    }

    // ── GET recommended plans with success probability ────────────────────────
    @GetMapping("/{id}/recommended-plans")
    public ResponseEntity<?> getRecommendedPlans(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(microloanService.getRecommendedPlans(id));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── GET payment info for a specific instalment (penalty calculated server-side) ──
    @GetMapping("/{id}/instalment/{month}/payment-info")
    public ResponseEntity<?> getInstalmentPaymentInfo(@PathVariable Long id,
                                                       @PathVariable int month) {
        try {
            return ResponseEntity.ok(microloanService.getInstalmentPaymentInfo(id, month));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── POST calculate schedule server-side ───────────────────────────────────
    @PostMapping("/{id}/calculate-schedule")
    public ResponseEntity<?> calculateSchedule(@PathVariable Long id,
                                                @RequestBody Map<String, Object> body) {
        try {
            String method = body.getOrDefault("repaymentMethod", "CONSTANT_ANNUITY").toString();
            // Optional insurance premium override — passed by frontend after insurance is created
            Double insurancePremiumOverride = null;
            if (body.containsKey("insurancePremium")) {
                Object val = body.get("insurancePremium");
                if (val != null) insurancePremiumOverride = Double.parseDouble(val.toString());
            }
            return ResponseEntity.ok(microloanService.calculateSchedule(id, method, insurancePremiumOverride));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // CONTRACT — Download auto-generated PDF contract
    //   GET /api/microloans/{id}/contract
    //   Available for DISBURSED loans only.
    //   Accessible by the borrower (client) and by admins.
    // ══════════════════════════════════════════════════════════════════════════
    @GetMapping("/{id}/contract")
    public ResponseEntity<?> downloadContract(@PathVariable Long id) {
        try {
            byte[] pdf = contractService.generateContract(id);
            String filename = "microloan-contract-MWL-" + String.format("%06d", id) + ".pdf";
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + filename + "\"")
                    .body(pdf);
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", ex.getMessage()));
        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Contract generation failed: " + ex.getMessage()));
        }
    }

    // Méthodes ADMIN
    @PostMapping
    public ResponseEntity<MicroloanResponseDTO> addMicroloan(@RequestBody MicroloanRequestDTO dto) {
        return new ResponseEntity<>(microloanService.create(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<MicroloanResponseDTO> updateMicroloan(@PathVariable Long id, @RequestBody MicroloanRequestDTO dto) {
        return ResponseEntity.ok(microloanService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMicroloan(@PathVariable Long id) {
        microloanService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal()))
            return null;
        return auth.getName();
    }
}