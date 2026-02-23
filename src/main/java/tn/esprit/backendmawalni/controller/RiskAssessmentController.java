package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.RiskAssessment;
import tn.esprit.backendmawalni.service.EarlyWithdrawalService;

import java.util.List;

@RestController
@RequestMapping("/api/risk")
@RequiredArgsConstructor
public class RiskAssessmentController {

    private final EarlyWithdrawalService.RiskAssessmentService service;

    // ─── CALCULATE RISK ───
    @PostMapping("/calculate/{projectId}")
    public ResponseEntity<RiskAssessment> calculate(@PathVariable Long projectId, @RequestBody Project project) {
        RiskAssessment assessment = service.calculateRisk(project);
        if (assessment != null) {
            return ResponseEntity.status(201).body(assessment);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── GET ALL ───
    @GetMapping
    public ResponseEntity<List<RiskAssessment>> getAll() {
        List<RiskAssessment> assessments = service.getAll();
        return ResponseEntity.ok(assessments);
    }

    // Optionnel : GET BY ID (ajout recommandé)
    @GetMapping("/{id}")
    public ResponseEntity<RiskAssessment> getById(@PathVariable Long id) {
        RiskAssessment assessment = service.getById(id);
        if (assessment != null) {
            return ResponseEntity.ok(assessment);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
