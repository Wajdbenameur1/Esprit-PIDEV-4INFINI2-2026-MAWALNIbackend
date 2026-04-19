package tn.esprit.backendmawalni.controller;

// ====================================================================
//  LOCALISATION :
//  src/main/java/tn/esprit/backendmawalni/controller/RiskPredictionController.java
//
//  Expose l'endpoint que Angular appelle :
//    GET  /api/ai/risk/{projectId}
//
//  Flux :
//    Angular  →  GET /api/ai/risk/42  (Spring :8082)
//    Spring   →  POST http://localhost:8000/api/dso1/predict  (FastAPI)
//    FastAPI  →  LDA + LogReg → JSON
//    Spring   →  retourne JSON à Angular
// ====================================================================

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.RiskPredictionDTO;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.repository.ProjectRepository;
import tn.esprit.backendmawalni.service.RiskPredictionAIService;

import java.util.Map;

@RestController
@RequestMapping("/api/ai/risk")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class RiskPredictionController {

    private final RiskPredictionAIService aiService;
    private final ProjectRepository       projectRepo;

    /**
     * GET /api/ai/risk/{projectId}
     *
     * Appelé par Angular dans le dashboard financier (onglet Snapshot).
     * Retourne la prédiction DSO1 pour le projet donné.
     *
     * Réponse JSON :
     * {
     *   "risk_level": "HIGH",
     *   "computed_risk_score": 72.4,
     *   "probability_high": 0.68,
     *   "probability_low_med": 0.32,
     *   "is_high_risk": true
     * }
     */
    @GetMapping("/{projectId}")
    public ResponseEntity<?> predictRisk(@PathVariable Long projectId) {

        // Chercher le projet
        Project project = projectRepo.findById(projectId).orElse(null);
        if (project == null) {
            return ResponseEntity.status(404)
                    .body(Map.of(
                            "success", false,
                            "message", "Projet introuvable : " + projectId
                    ));
        }

        try {
            // Appeler FastAPI via RiskPredictionAIService
            RiskPredictionDTO prediction = aiService.predictRisk(project);
            return ResponseEntity.ok(prediction);

        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body(Map.of(
                            "success", false,
                            "message", "Erreur prédiction IA : " + e.getMessage()
                    ));
        }
    }
}