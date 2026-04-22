package tn.esprit.backendmawalni.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.PaymentProofDecisionDTO;
import tn.esprit.backendmawalni.dto.PaymentProofResponseDTO;
import tn.esprit.backendmawalni.service.PaymentProofService;

import java.util.List;

@RestController
@RequestMapping("/api/payment-proofs")
@CrossOrigin("*")
public class PaymentProofController {

    private final PaymentProofService paymentProofService;

    public PaymentProofController(PaymentProofService paymentProofService) {
        this.paymentProofService = paymentProofService;
    }

    @PostMapping("/upload/{blockedAccountId}")
    public PaymentProofResponseDTO upload(@PathVariable Long blockedAccountId,
                                          @RequestParam("file") MultipartFile file,
                                          Authentication authentication) {
        String userEmail = authentication.getName();
        return paymentProofService.upload(blockedAccountId, file, userEmail);
    }

    @GetMapping("/my/{blockedAccountId}")
    public List<PaymentProofResponseDTO> getMyProofs(@PathVariable Long blockedAccountId,
                                                     Authentication authentication) {
        String userEmail = authentication.getName();
        return paymentProofService.getMyProofs(blockedAccountId, userEmail);
    }

    @GetMapping("/pending")
    public List<PaymentProofResponseDTO> getPendingProofs(Authentication authentication) {
        String adminEmail = authentication.getName();
        return paymentProofService.getPendingProofs(adminEmail);
    }

    @PutMapping("/{proofId}/decision")
    public PaymentProofResponseDTO decide(@PathVariable Long proofId,
                                          @RequestBody PaymentProofDecisionDTO dto,
                                          Authentication authentication) {
        String adminEmail = authentication.getName();
        return paymentProofService.decide(proofId, dto, adminEmail);
    }
}