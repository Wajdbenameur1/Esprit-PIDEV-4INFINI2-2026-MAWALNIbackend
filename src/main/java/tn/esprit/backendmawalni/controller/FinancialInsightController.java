package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.FinancialInsight;
import tn.esprit.backendmawalni.service.FinancialInsightService;
import tn.esprit.backendmawalni.dto.FinancialInsightDTO;
import tn.esprit.backendmawalni.repository.FinancialInsightRepository;

import java.util.List;

@RestController
@RequestMapping("/api/financial-insights")
@RequiredArgsConstructor
public class FinancialInsightController {

    private final FinancialInsightService financialInsightService;
    private final FinancialInsightRepository financialInsightRepository;

    // GET ALL
    @GetMapping
    public ResponseEntity<?> getAllInsights() {
        try {
            List<FinancialInsightDTO> insights = financialInsightRepository.findAllAsDTO();
            return ResponseEntity.ok(insights);
        } catch (Exception e) {
            e.printStackTrace(); // ← ajoute ça
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }


    // GET ONE
    @GetMapping("/{id}")
    public ResponseEntity<FinancialInsight> getInsight(@PathVariable Long id) {
        return ResponseEntity.ok(financialInsightService.getInsightById(id));
    }

    // CREATE / ADD
    @PostMapping
    public ResponseEntity<FinancialInsight> addInsight(@RequestBody FinancialInsight insight) {
        FinancialInsight created = financialInsightService.createInsight(insight);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FinancialInsight> updateInsight(
            @PathVariable Long id,
            @RequestBody FinancialInsight insight) {
        FinancialInsight updated = financialInsightService.updateInsight(id, insight);
        return ResponseEntity.ok(updated);
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInsight(@PathVariable Long id) {
        financialInsightService.deleteInsight(id);
        return ResponseEntity.noContent().build();
    }

    // GET Insight par Commentaire
    @GetMapping("/by-comment/{commentId}")
    public ResponseEntity<FinancialInsight> getInsightByComment(@PathVariable Long commentId) {
        return ResponseEntity.ok(financialInsightService.getInsightByComment(commentId));
    }

    @GetMapping("/blog/{blogId}")
    public ResponseEntity<List<FinancialInsight>> getInsightsByBlog(@PathVariable Long blogId) {
        return ResponseEntity.ok(financialInsightService.getInsightsByBlog(blogId));
    }
}
