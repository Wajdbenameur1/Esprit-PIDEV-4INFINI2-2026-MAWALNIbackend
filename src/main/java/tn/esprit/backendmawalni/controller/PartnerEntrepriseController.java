package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.PartnerEntrepriseDTO;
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

    // POST — user affecté automatiquement via JWT
    @PostMapping
    public ResponseEntity<PartnerEntrepriseDTO> createPartner(
            @Valid @RequestBody PartnerEntrepriseDTO dto,
            Authentication authentication) {
        return new ResponseEntity<>(
                partnerEntrepriseService.createPartnerEntreprise(dto, authentication.getName()),
                HttpStatus.CREATED);
    }

    // GET /my — partenaires du user connecté
    @GetMapping("/my")
    public ResponseEntity<List<PartnerEntrepriseDTO>> getMyPartners(Authentication authentication) {
        return ResponseEntity.ok(
                partnerEntrepriseService.getMyPartnerEntreprises(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PartnerEntrepriseDTO> getPartnerById(@PathVariable Long id) {
        return ResponseEntity.ok(partnerEntrepriseService.getPartnerEntrepriseById(id));
    }

    @GetMapping
    public ResponseEntity<List<PartnerEntrepriseDTO>> getAllPartners() {
        return ResponseEntity.ok(partnerEntrepriseService.getAllPartnerEntreprises());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<PartnerEntrepriseDTO>> getPartnersByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(partnerEntrepriseService.getPartnerEntreprisesByUserId(userId));
    }

    @GetMapping("/sector/{sector}")
    public ResponseEntity<List<PartnerEntrepriseDTO>> getPartnersBySector(@PathVariable String sector) {
        return ResponseEntity.ok(partnerEntrepriseService.getPartnerEntreprisesBySector(sector));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PartnerEntrepriseDTO> updatePartner(
            @PathVariable Long id,
            @RequestBody PartnerEntrepriseDTO dto) {
        return ResponseEntity.ok(partnerEntrepriseService.updatePartnerEntreprise(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePartner(@PathVariable Long id) {
        partnerEntrepriseService.deletePartnerEntreprise(id);
        return ResponseEntity.noContent().build();
    }
}