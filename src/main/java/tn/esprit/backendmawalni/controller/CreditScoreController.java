package tn.esprit.backendmawalni.controller;

import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CreditScoreRequestDTO;
import tn.esprit.backendmawalni.dto.CreditScoreResponseDTO;
import tn.esprit.backendmawalni.dto.CreditScoringResponseDTO;
import tn.esprit.backendmawalni.dto.ScoringUserDTO;
import tn.esprit.backendmawalni.service.CreditScoreService;
import tn.esprit.backendmawalni.service.CreditScoringService;

import java.util.List;

@RestController
@RequestMapping("/credit-scores")
@CrossOrigin(origins = "http://localhost:4200")
public class CreditScoreController {

    private final CreditScoreService creditScoreService;
    private final CreditScoringService creditScoringService;

    public CreditScoreController(CreditScoreService creditScoreService,
                                 CreditScoringService creditScoringService) {
        this.creditScoreService = creditScoreService;
        this.creditScoringService = creditScoringService;
    }

    // USERS FOR SCORING PAGE
    @GetMapping("/users")
    public List<ScoringUserDTO> getUsersForScoring() {
        return creditScoreService.getUsersForScoring();
    }

    // IMPORTANT: REAL RECALCULATE FROM DATABASE + FASTAPI MODEL
    @PostMapping("/predict/{userId}")
    public CreditScoringResponseDTO predictByUser(@PathVariable Long userId) {
        return creditScoringService.calculateScoreByUserId(userId);
    }

    // CREATE MANUAL / OLD
    @PostMapping("/{userId}")
    public CreditScoreResponseDTO addCreditScore(@PathVariable Long userId,
                                                 @RequestBody CreditScoreRequestDTO dto) {
        return creditScoreService.addCreditScore(userId, dto);
    }

    // READ ALL SAVED SCORES
    @GetMapping
    public List<CreditScoreResponseDTO> getAll() {
        return creditScoreService.getAll();
    }

    // READ ONE SAVED SCORE BY SCORE ID
    @GetMapping("/{id}")
    public CreditScoreResponseDTO getById(@PathVariable Long id) {
        return creditScoreService.getById(id);
    }

    // READ SAVED SCORE BY USER ID
    // This does NOT recalculate. It returns stored score only.
    @GetMapping("/user/{userId}")
    public CreditScoreResponseDTO getByUser(@PathVariable Long userId) {
        return creditScoreService.getByUser(userId);
    }

    // UPDATE SAVED SCORE
    @PutMapping("/{id}")
    public CreditScoreResponseDTO update(@PathVariable Long id,
                                         @RequestBody CreditScoreRequestDTO dto) {
        return creditScoreService.update(id, dto);
    }

    // DELETE SAVED SCORE
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        creditScoreService.delete(id);
    }
}