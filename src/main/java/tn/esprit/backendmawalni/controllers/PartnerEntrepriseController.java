package tn.esprit.backendmawalni.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import tn.esprit.backendmawalni.services.IPartenerEntrepriseService;
import java.util.List;

@RestController
@RequestMapping("/api/partner-entreprises")
@CrossOrigin(origins = "*")
public class PartnerEntrepriseController {

    private final IPartenerEntrepriseService partnerEntrepriseService;

    // ← CONSTRUCTEUR MANUEL AJOUTÉ
    public PartnerEntrepriseController(IPartenerEntrepriseService partnerEntrepriseService) {
        this.partnerEntrepriseService = partnerEntrepriseService;
    }

    // CREATE
    @PostMapping
    public ResponseEntity<PartnerEntreprise> createPartner(@RequestBody PartnerEntreprise partnerEntreprise) {
        PartnerEntreprise created = partnerEntrepriseService.createPartnerEntreprise(partnerEntreprise);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // READ - Par ID
    @GetMapping("/{id}")
    public ResponseEntity<PartnerEntreprise> getPartnerById(@PathVariable Long id) {
        PartnerEntreprise partner = partnerEntrepriseService.getPartnerEntrepriseById(id);
        return ResponseEntity.ok(partner);
    }

    // READ - Tous
    @GetMapping
    public ResponseEntity<List<PartnerEntreprise>> getAllPartners() {
        List<PartnerEntreprise> partners = partnerEntrepriseService.getAllPartnerEntreprises();
        return ResponseEntity.ok(partners);
    }

    // READ - Par User
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<PartnerEntreprise>> getPartnersByUserId(@PathVariable Long userId) {
        List<PartnerEntreprise> partners = partnerEntrepriseService.getPartnerEntreprisesByUserId(userId);
        return ResponseEntity.ok(partners);
    }

    // READ - Par Sector
    @GetMapping("/sector/{sector}")
    public ResponseEntity<List<PartnerEntreprise>> getPartnersBySector(@PathVariable String sector) {
        List<PartnerEntreprise> partners = partnerEntrepriseService.getPartnerEntreprisesBySector(sector);
        return ResponseEntity.ok(partners);
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<PartnerEntreprise> updatePartner(
            @PathVariable Long id,
            @RequestBody PartnerEntreprise partnerEntreprise) {
        PartnerEntreprise updated = partnerEntrepriseService.updatePartnerEntreprise(id, partnerEntreprise);
        return ResponseEntity.ok(updated);
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePartner(@PathVariable Long id) {
        partnerEntrepriseService.deletePartnerEntreprise(id);
        return ResponseEntity.noContent().build();
    }
}