package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CreditScoringRequestDTO;
import tn.esprit.backendmawalni.dto.CreditScoringResponseDTO;
import tn.esprit.backendmawalni.service.CreditScoringService;

@RestController
@RequestMapping("/api/credit-scoring")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class CreditScoringController {

    private final CreditScoringService creditScoringService;

    @PostMapping("/predict")
    public CreditScoringResponseDTO predict(@RequestBody CreditScoringRequestDTO request) {
        return creditScoringService.calculateScore(request);
    }
    @PostMapping("/predict/client/{userId}")
    public CreditScoringResponseDTO predictByClient(@PathVariable Long userId) {
        return creditScoringService.calculateScoreByUserId(userId);
    }
}