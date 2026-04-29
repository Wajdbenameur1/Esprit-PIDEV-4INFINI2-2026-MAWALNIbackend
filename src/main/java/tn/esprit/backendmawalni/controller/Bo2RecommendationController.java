package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.repository.MicroloanRepository;
import tn.esprit.backendmawalni.repository.ServiceRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.Bo2RecommendationService;
import tn.esprit.backendmawalni.service.Bo2RecommendationService.RecommendRequest;
import tn.esprit.backendmawalni.service.Bo2RecommendationService.ServiceRecommendation;
import tn.esprit.backendmawalni.service.impl.ServiceServiceImpl;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Returns real DB services recommended by BO2 ML model.
 * GET /api/bo2/recommend/product?serviceId=X&topN=4
 */
@RestController
@RequestMapping("/api/bo2")
@RequiredArgsConstructor
public class Bo2RecommendationController {

    private final Bo2RecommendationService bo2Service;
    private final UserRepository           userRepository;
    private final MicroloanRepository      microloanRepository;
    private final ServiceRepository        serviceRepository;
    private final ServiceServiceImpl       serviceServiceImpl;

    /** GET /api/bo2/recommend/product — returns real DB services matching BO2 recommended categories */
    @GetMapping("/recommend/product")
    public ResponseEntity<?> recommendForProduct(
            @RequestParam(required = false) Long serviceId,
            @RequestParam(defaultValue = "4") int topN) {
        try {
            RecommendRequest req = buildRequest(serviceId);

            // Call BO2 to get recommended categories
            var bo2Result = bo2Service.recommend(req);

            // Get unique categories from BO2 recommendations
            List<String> bo2Categories = bo2Result.recommendations.stream()
                .map(r -> r.category)
                .distinct()
                .collect(Collectors.toList());

            // Get all real DB categories
            List<String> dbCategories = serviceRepository.findAllDistinctCategories();

            // Find DB categories that best match BO2 categories
            List<String> matchedCategories = new ArrayList<>();
            for (String bo2Cat : bo2Categories) {
                String bo2Lower = bo2Cat.toLowerCase();
                for (String dbCat : dbCategories) {
                    String dbLower = dbCat.toLowerCase();
                    // Fuzzy match: check if any word overlaps
                    if (wordsOverlap(bo2Lower, dbLower) && !matchedCategories.contains(dbCat)) {
                        matchedCategories.add(dbCat);
                    }
                }
            }

            // If no category match, use all DB categories (fallback)
            if (matchedCategories.isEmpty()) {
                matchedCategories = dbCategories;
            }

            // Fetch real services from matched categories, exclude current service
            List<tn.esprit.backendmawalni.entities.Service> realServices = new ArrayList<>();
            for (String cat : matchedCategories) {
                List<tn.esprit.backendmawalni.entities.Service> catServices =
                    serviceRepository.findByCategory(cat);
                realServices.addAll(catServices);
                if (realServices.size() >= topN * 2) break;
            }

            // Shuffle for variety and limit
            Collections.shuffle(realServices);
            final Long excludeId = serviceId;
            List<Map<String, Object>> result = realServices.stream()
                .filter(s -> excludeId == null || !s.getServiceId().equals(excludeId))
                .limit(topN)
                .map(s -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("service_id",   s.getServiceId());
                    m.put("name",         s.getNameService());
                    m.put("category",     s.getCategory() != null ? s.getCategory() : "");
                    m.put("price",        s.getPrice() != null ? s.getPrice() : 0.0);
                    m.put("description",  s.getDescription() != null ? s.getDescription() : "");
                    m.put("has_image",    s.getImageData() != null);
                    return m;
                })
                .collect(Collectors.toList());

            return ResponseEntity.ok(Map.of(
                "cluster",         bo2Result.cluster,
                "recommendations", result,
                "top_n",           result.size()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("message", e.getMessage()));
        }
    }

    /** POST /api/bo2/recommend — raw BO2 result */
    @PostMapping("/recommend")
    public ResponseEntity<?> recommendCustom(@RequestBody RecommendRequest req) {
        try { return ResponseEntity.ok(bo2Service.recommend(req)); }
        catch (Exception e) { return ResponseEntity.internalServerError().body(Map.of("message", e.getMessage())); }
    }

    private RecommendRequest buildRequest(Long serviceId) {
        RecommendRequest req = new RecommendRequest();
        req.top_n = 6;
        String email = currentEmail();
        if (email != null) {
            userRepository.findByEmail(email).ifPresent(user -> {
                req.salary = user.getSalary() != null ? user.getSalary() : 2000.0;
            });
        }
        if (req.salary == 0) req.salary = 2000.0;
        req.avg_cash_flow   = req.salary * 0.3;
        req.loan_amount     = req.salary * 6;
        req.duration_months = 12;
        req.dscr_approx     = 2.0;
        return req;
    }

    /** Check if two category strings share at least one meaningful word */
    private boolean wordsOverlap(String a, String b) {
        Set<String> wordsA = new HashSet<>(Arrays.asList(a.split("[\\s&/,_-]+")));
        Set<String> wordsB = new HashSet<>(Arrays.asList(b.split("[\\s&/,_-]+")));
        wordsA.removeIf(w -> w.length() < 3); // ignore short words
        wordsB.removeIf(w -> w.length() < 3);
        for (String w : wordsA) {
            if (wordsB.contains(w) || b.contains(w) || a.contains(String.join("", wordsB))) return true;
        }
        return false;
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) return null;
        return auth.getName();
    }
}
