package tn.esprit.backendmawalni.controller;

import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CreditScoreRequestDTO;
import tn.esprit.backendmawalni.dto.CreditScoreResponseDTO;
import tn.esprit.backendmawalni.service.CreditScoreService;

import java.util.List;

@RestController
@RequestMapping("/credit-scores")
public class CreditScoreController {

    private final CreditScoreService creditScoreService;

    public CreditScoreController(CreditScoreService creditScoreService) {
        this.creditScoreService = creditScoreService;
    }

    // CREATE
    @PostMapping("/{userId}")
    public CreditScoreResponseDTO addCreditScore(@PathVariable Long userId,
                                                 @RequestBody CreditScoreRequestDTO dto) {
        return creditScoreService.addCreditScore(userId, dto);
    }

    // READ ALL
    @GetMapping
    public List<CreditScoreResponseDTO> getAll() {
        return creditScoreService.getAll();
    }

    // READ ONE
    @GetMapping("/{id}")
    public CreditScoreResponseDTO getById(@PathVariable Long id) {
        return creditScoreService.getById(id);
    }

    // READ BY USER
    @GetMapping("/user/{userId}")
    public CreditScoreResponseDTO getByUser(@PathVariable Long userId) {
        return creditScoreService.getByUser(userId);
    }

    // UPDATE
    @PutMapping("/{id}")
    public CreditScoreResponseDTO update(@PathVariable Long id,
                                         @RequestBody CreditScoreRequestDTO dto) {
        return creditScoreService.update(id, dto);
    }

    // DELETE
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        creditScoreService.delete(id);
    }
}
