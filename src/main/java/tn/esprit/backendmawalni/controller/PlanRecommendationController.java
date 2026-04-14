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
 * BO3 — Plan Recommendation Controller
 * POST /api/microloans/{loanId}/recommend-plan
 *
 * Angular appelle cet endpoint au step 2 (choix du plan).
 * Le service charge le profil financier du client + le prêt approuvé,
 * calcule les scores DSO3, et retourne le top-3 avec probabilités.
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
     * Charge automatiquement le profil depuis la DB et retourne les 3 plans recommandés.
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

            // Build client profile from DB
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
     * Permet de passer un profil custom (pour tests ou cas où le profil DB est incomplet).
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

    // ── Helper ───────────────────────────────────────────────────────────────────

    private ClientProfile buildProfile(User user, Microloan loan) {
        ClientProfile p = new ClientProfile();

        // Salary from user profile
        p.salary = user.getSalary() != null ? user.getSalary() : 0;

        // Loan details
        p.loanAmount      = loan.getAmount();
        p.durationMonths  = loan.getDurationMonths() != null ? loan.getDurationMonths() : 24;

        // Financial indicators — use salary-based estimates if financial_snapshot not available
        // In production, load these from financial_snapshot aggregations
        p.avgCashFlow      = p.salary * 0.3;   // approximation: 30% of salary as free cash flow
        p.minCashFlow      = p.avgCashFlow * 0.5;
        p.maxCashFlow      = p.avgCashFlow * 1.8;
        p.cashFlowStability = 1.5;
        p.avgDebtRatio     = 0.35;              // default moderate debt ratio

        // Personal info
        p.familyBurden  = (user.getNumberOfChildren() != null ? user.getNumberOfChildren() : 0)
                + (user.getMaritalStatus() != null && user.getMaritalStatus().name().equals("MARRIED") ? 1 : 0);
        p.isOwner       = user.getHousingStatus() != null && user.getHousingStatus().name().equals("OWNER");
        p.isMarried     = user.getMaritalStatus() != null && user.getMaritalStatus().name().equals("MARRIED");
        p.guarantorRatio = loan.getProject() != null && loan.getProject().getGuarantorAmount() != null
                ? loan.getProject().getGuarantorAmount() / (loan.getProject().getMaxAmount() + 1)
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