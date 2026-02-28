package tn.esprit.backendmawalni.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Service;
import tn.esprit.backendmawalni.services.IServiceService;
import java.util.List;

@RestController
@RequestMapping("/api/services")
@CrossOrigin(origins = "*")
public class ServiceController {

    private final IServiceService serviceService;

    public ServiceController(IServiceService serviceService) {
        this.serviceService = serviceService;
    }

    // CREATE
    // POST /api/services?partnerEntrepriseId=1
    @PostMapping
    public ResponseEntity<Service> createService(
            @RequestBody Service service,
            @RequestParam Long partnerEntrepriseId) {
        Service created = serviceService.createService(service, partnerEntrepriseId);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // READ - Par ID
    @GetMapping("/{id}")
    public ResponseEntity<Service> getServiceById(@PathVariable Long id) {
        return ResponseEntity.ok(serviceService.getServiceById(id));
    }

    // READ - Tous
    @GetMapping
    public ResponseEntity<List<Service>> getAllServices() {
        return ResponseEntity.ok(serviceService.getAllServices());
    }

    // READ - Par Partner
    @GetMapping("/partner/{partnerId}")
    public ResponseEntity<List<Service>> getServicesByPartner(@PathVariable Long partnerId) {
        return ResponseEntity.ok(serviceService.getServicesByPartnerEntrepriseId(partnerId));
    }

    // READ - Recherche par nom
    @GetMapping("/search")
    public ResponseEntity<List<Service>> searchServices(@RequestParam String name) {
        return ResponseEntity.ok(serviceService.searchServicesByName(name));
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<Service> updateService(@PathVariable Long id, @RequestBody Service service) {
        return ResponseEntity.ok(serviceService.updateService(id, service));
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteService(@PathVariable Long id) {
        serviceService.deleteService(id);
        return ResponseEntity.noContent().build();
    }
}