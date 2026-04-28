package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Microloan;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.MicroloanRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.Bo2RecommendationService;
import tn.esprit.backendmawalni.service.Bo2RecommendationService.RecommendRequest;

import java.util.List;
import java.util.Map;

/**
 * GET /api/bo2/recommend?loanId=X  — returns service recommendations for a client
 * POST /api/bo2/recommend           — accepts a custom profile body
 */
@RestController
@RequestMapping("/api/bo2")
@RequiredArgsConstructor
public class Bo2RecommendationController {

    private final Bo2RecommendationService bo2Service;
    private final UserRepository           userRepository;
    private final MicroloanRepository      microloanRepository;

    /** GET /api/bo2/recommend?loanId=X — auto-builds profile from loan + user */
    @GetMapping("/recommend")
    public ResponseEntity<?> recommendForLoan(@RequestParam(required = false) Long loanId) {
        try {
            RecommendRequest req = new RecommendRequest();

            // Try to enrich from loan + user data
            String email = currentEmail();
            if (email != null) {
                userRepository.findByEmail(email).ifPresent(user -> {
                    req.salary = user.getSalary() != null ? user.getSalary() : 0.0;
                });
            }

            if (loanId != null) {
                microloanRepository.findById(loanId).ifPresent(loan -> {
                    req.loan_amount      = loan.getAmount();
                    req.duration_months  = loan.getDurationMonths() != null ? loan.getDurationMonths() : 12;
                    if (req.salary > 0) {
                        req.loan_to_salary_ratio = req.loan_amount / req.salary;
                        double monthly = req.loan_amount / Math.max(1, req.duration_months);
                        req.dscr_approx = req.salary > 0 ? req.salary / monthly : 1.0;
                    }
                });
            }

            return ResponseEntity.ok(bo2Service.recommend(req));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("message", e.getMessage()));
        }
    }

    /** POST /api/bo2/recommend — custom profile */
    @PostMapping("/recommend")
    public ResponseEntity<?> recommendCustom(@RequestBody RecommendRequest req) {
        try {
            return ResponseEntity.ok(bo2Service.recommend(req));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("message", e.getMessage()));
        }
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) return null;
        return auth.getName();
    }
}
