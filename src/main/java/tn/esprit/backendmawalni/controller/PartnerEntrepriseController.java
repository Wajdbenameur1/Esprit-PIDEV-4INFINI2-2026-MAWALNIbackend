package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.service.IPartenerEntrepriseService;
import java.util.List;

@RestController
@RequestMapping("/api/partner-entreprises")
@CrossOrigin(origins = "*")
public class PartnerEntrepriseController {

    private final IPartenerEntrepriseService partnerEntrepriseService;

    public PartnerEntrepriseController(IPartenerEntrepriseService partnerEntrepriseService) {
        this.partnerEntrepriseService = partnerEntrepriseService;
    }

    @PostMapping
    public ResponseEntity<PartnerEntreprise> createPartner(
            @Valid @RequestBody PartnerEntreprise partnerEntreprise,
            Authentication authentication) {
        return new ResponseEntity<>(
                partnerEntrepriseService.createPartnerEntreprise(
                        partnerEntreprise, authentication.getName()),
                HttpStatus.CREATED);
    }

    /**
     * ✅ GET /api/partner-entreprises/my
     * Retourne les partenaires du user connecté (JWT).
     * Utilisé pour le dropdown dans le formulaire de création de service.
     */
    @GetMapping("/my")
    public ResponseEntity<List<PartnerEntreprise>> getMyPartners(Authentication authentication) {
        return ResponseEntity.ok(
                partnerEntrepriseService.getMyPartnerEntreprises(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PartnerEntreprise> getPartnerById(@PathVariable Long id) {
        return ResponseEntity.ok(partnerEntrepriseService.getPartnerEntrepriseById(id));
    }

    @GetMapping
    public ResponseEntity<List<PartnerEntreprise>> getAllPartners() {
        return ResponseEntity.ok(partnerEntrepriseService.getAllPartnerEntreprises());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<PartnerEntreprise>> getPartnersByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(partnerEntrepriseService.getPartnerEntreprisesByUserId(userId));
    }

    @GetMapping("/sector/{sector}")
    public ResponseEntity<List<PartnerEntreprise>> getPartnersBySector(@PathVariable String sector) {
        return ResponseEntity.ok(partnerEntrepriseService.getPartnerEntreprisesBySector(sector));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PartnerEntreprise> updatePartner(
            @PathVariable Long id,
            @Valid @RequestBody PartnerEntreprise partnerEntreprise) {
        return ResponseEntity.ok(
                partnerEntrepriseService.updatePartnerEntreprise(id, partnerEntreprise));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePartner(@PathVariable Long id) {
        partnerEntrepriseService.deletePartnerEntreprise(id);
        return ResponseEntity.noContent().build();
    }
}