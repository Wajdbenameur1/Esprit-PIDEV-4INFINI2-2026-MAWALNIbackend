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

    // ← CONSTRUCTEUR MANUEL AJOUTÉ
    public ServiceController(IServiceService serviceService) {
        this.serviceService = serviceService;
    }

    // CREATE
    @PostMapping
    public ResponseEntity<Service> createService(@RequestBody Service service) {
        Service created = serviceService.createService(service);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // READ - Par ID
    @GetMapping("/{id}")
    public ResponseEntity<Service> getServiceById(@PathVariable Long id) {
        Service service = serviceService.getServiceById(id);
        return ResponseEntity.ok(service);
    }

    // READ - Tous
    @GetMapping
    public ResponseEntity<List<Service>> getAllServices() {
        List<Service> services = serviceService.getAllServices();
        return ResponseEntity.ok(services);
    }

    // READ - Par Partner
    @GetMapping("/partner/{partnerId}")
    public ResponseEntity<List<Service>> getServicesByPartner(@PathVariable Long partnerId) {
        List<Service> services = serviceService.getServicesByPartnerEntrepriseId(partnerId);
        return ResponseEntity.ok(services);
    }

    // READ - Recherche par nom
    @GetMapping("/search")
    public ResponseEntity<List<Service>> searchServices(@RequestParam String name) {
        List<Service> services = serviceService.searchServicesByName(name);
        return ResponseEntity.ok(services);
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<Service> updateService(@PathVariable Long id, @RequestBody Service service) {
        Service updated = serviceService.updateService(id, service);
        return ResponseEntity.ok(updated);
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteService(@PathVariable Long id) {
        serviceService.deleteService(id);
        return ResponseEntity.noContent().build();
    }
}