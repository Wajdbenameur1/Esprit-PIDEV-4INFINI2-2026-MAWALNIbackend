package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Service;
import tn.esprit.backendmawalni.service.IServiceService;
import java.util.List;

@RestController
@RequestMapping("/api/services")
@CrossOrigin(origins = "*")
public class ServiceController {

    private final IServiceService serviceService;

    public ServiceController(IServiceService serviceService) {
        this.serviceService = serviceService;
    }

    /**
     * POST /api/services?partnerEntrepriseId=1
     * partnerEntrepriseId est choisi par l'utilisateur depuis le dropdown
     * (liste filtrée sur ses propres partenaires côté frontend).
     */
    @PostMapping
    public ResponseEntity<Service> createService(
            @Valid @RequestBody Service service,
            @RequestParam Long partnerEntrepriseId) {
        return new ResponseEntity<>(
                serviceService.createService(service, partnerEntrepriseId),
                HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Service> getServiceById(@PathVariable Long id) {
        return ResponseEntity.ok(serviceService.getServiceById(id));
    }

    @GetMapping
    public ResponseEntity<List<Service>> getAllServices() {
        return ResponseEntity.ok(serviceService.getAllServices());
    }

    @GetMapping("/partner/{partnerId}")
    public ResponseEntity<List<Service>> getServicesByPartner(@PathVariable Long partnerId) {
        return ResponseEntity.ok(serviceService.getServicesByPartnerEntrepriseId(partnerId));
    }

    @GetMapping("/search")
    public ResponseEntity<List<Service>> searchServices(@RequestParam String name) {
        return ResponseEntity.ok(serviceService.searchServicesByName(name));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Service> updateService(
            @PathVariable Long id,
            @Valid @RequestBody Service service) {
        return ResponseEntity.ok(serviceService.updateService(id, service));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteService(@PathVariable Long id) {
        serviceService.deleteService(id);
        return ResponseEntity.noContent().build();
    }
}