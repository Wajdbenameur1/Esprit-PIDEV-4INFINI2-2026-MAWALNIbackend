package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.repository.MicroloanRepository;
import tn.esprit.backendmawalni.service.PlanRecommendationService;
import tn.esprit.backendmawalni.service.PlanRecommendationService.ClientProfile;
import tn.esprit.backendmawalni.service.PlanRecommendationService.RecommendationResult;
import tn.esprit.backendmawalni.entities.Microloan;

import java.util.Map;

/**
 * Plan Recommendation Controller (JPMML Edition)
 * Loads client profile from DB and calls the PMML model.
 */
@RestController
@RequestMapping("/api/microloans")
@RequiredArgsConstructor
public class PlanRecommendationController {

    private final PlanRecommendationService recommendationService;
    private final UserRepository            userRepository;
    private final MicroloanRepository       microloanRepository;

    /**
     * GET /api/microloans/{loanId}/recommend-plan
     * Loads profile from DB and calls the PMML model.
     */
    @GetMapping("/{loanId}/recommend-plan")
    public ResponseEntity<?> recommendPlan(@PathVariable Long loanId) {
        try {
            String email = currentEmail();
            if (email == null)
                return ResponseEntity.status(401).body(Map.of("message", "Authentication required."));

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found: " + email));

            Microloan loan = microloanRepository.findById(loanId)
                    .orElseThrow(() -> new RuntimeException("Loan not found: " + loanId));

            if (!loan.getUser().getUserId().equals(user.getUserId()))
                return ResponseEntity.status(403).body(Map.of("message", "Access denied."));

            if (!"APPROVED".equals(loan.getStatus().name()))
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Loan must be APPROVED to receive plan recommendations."));

            ClientProfile profile = buildProfile(user, loan);
            RecommendationResult result = recommendationService.recommend(profile);
            return ResponseEntity.ok(result);

        } catch (Exception ex) {
            ex.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Recommendation failed: " + ex.getMessage()));
        }
    }

    /**
     * POST /api/microloans/{loanId}/recommend-plan
     * Custom profile (testing, Angular integration, etc.).
     */
    @PostMapping("/{loanId}/recommend-plan")
    public ResponseEntity<?> recommendPlanCustom(@PathVariable Long loanId,
                                                 @RequestBody ClientProfile profile) {
        try {
            RecommendationResult result = recommendationService.recommend(profile);
            return ResponseEntity.ok(result);
        } catch (Exception ex) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Recommendation failed: " + ex.getMessage()));
        }
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private ClientProfile buildProfile(User user, Microloan loan) {
        ClientProfile p = new ClientProfile();

        // Monthly income (salary)
        p.salary = user.getSalary() != null ? user.getSalary() : 0;

        // Loan data
        p.loanAmount     = loan.getAmount();
        p.durationMonths = loan.getDurationMonths() != null ? loan.getDurationMonths() : 24;

        // Cash flow indicators — estimated from salary if no financial snapshot available
        p.avgCashFlow      = p.salary * 0.30;
        p.minCashFlow      = p.avgCashFlow * 0.50;
        p.maxCashFlow      = p.avgCashFlow * 1.80;
        p.cashFlowStability = 1.5;
        p.avgDebtRatio     = 0.35;

        // Personal data
        int children  = user.getNumberOfChildren() != null ? user.getNumberOfChildren() : 0;
        boolean married = user.getMaritalStatus() != null
                && user.getMaritalStatus().name().equals("MARRIED");
        p.familyBurden = children + (married ? 1 : 0);
        p.isOwner      = user.getHousingStatus() != null
                && user.getHousingStatus().name().equals("OWNER");
        p.isMarried    = married;

        // Guarantor ratio
        p.guarantorRatio = loan.getProject() != null
                && loan.getProject().getGuarantorAmount() != null
                ? loan.getProject().getGuarantorAmount()
                / (loan.getProject().getMaxAmount() + 1)
                : 0.5;

        return p;
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal()))
            return null;
        return auth.getName();
    }
}