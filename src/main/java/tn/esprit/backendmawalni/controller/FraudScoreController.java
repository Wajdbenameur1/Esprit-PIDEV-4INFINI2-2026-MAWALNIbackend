package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.FraudScoreDTO;
import tn.esprit.backendmawalni.service.IFraudScoreService;

import java.util.List;

@RestController
@RequestMapping("/api/fraud")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class FraudScoreController {

    private final IFraudScoreService fraudScoreService;

    @GetMapping("/transaction/{id}")
    public ResponseEntity<FraudScoreDTO> scoreOne(@PathVariable Long id) {
        return ResponseEntity.ok(fraudScoreService.scoreTransaction(id));
    }

    @GetMapping("/card/{cardId}")
    public ResponseEntity<List<FraudScoreDTO>> scoreByCard(@PathVariable Long cardId) {
        return ResponseEntity.ok(fraudScoreService.scoreAllByCard(cardId));
    }

    @GetMapping("/high-risk")
    public ResponseEntity<List<FraudScoreDTO>> highRisk() {
        return ResponseEntity.ok(fraudScoreService.getHighRiskTransactions());
    }
}