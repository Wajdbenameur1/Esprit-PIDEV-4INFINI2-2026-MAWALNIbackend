package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.CategoryListDTO;
import tn.esprit.backendmawalni.dto.ServiceDTO;
import tn.esprit.backendmawalni.service.IServiceService;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/services")
@CrossOrigin(origins = "*")
public class ServiceController {

    private final IServiceService serviceService;

    public ServiceController(IServiceService serviceService) {
        this.serviceService = serviceService;
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<ServiceDTO> createService(
            @Valid @RequestBody ServiceDTO dto,
            @RequestParam Long partnerEntrepriseId) {
        return new ResponseEntity<>(
                serviceService.createService(dto, partnerEntrepriseId),
                HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ServiceDTO> getServiceById(@PathVariable Long id) {
        return ResponseEntity.ok(serviceService.getServiceById(id));
    }

    @GetMapping
    public ResponseEntity<List<ServiceDTO>> getAllServices() {
        return ResponseEntity.ok(serviceService.getAllServices());
    }

    @GetMapping("/partner/{partnerId}")
    public ResponseEntity<List<ServiceDTO>> getServicesByPartner(@PathVariable Long partnerId) {
        return ResponseEntity.ok(serviceService.getServicesByPartnerEntrepriseId(partnerId));
    }

    @GetMapping("/search")
    public ResponseEntity<List<ServiceDTO>> searchServices(@RequestParam String name) {
        return ResponseEntity.ok(serviceService.searchServicesByName(name));
    }

    @GetMapping("/filter")
    public ResponseEntity<List<ServiceDTO>> filterByCategory(
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(serviceService.getServicesByCategory(category));
    }

    @GetMapping("/categories")
    public ResponseEntity<CategoryListDTO> getAllCategories() {
        return ResponseEntity.ok(serviceService.getAllCategories());
    }

    @PutMapping("/{id}")
    public ResponseEntity<ServiceDTO> updateService(
            @PathVariable Long id,
            @RequestBody ServiceDTO dto) {
        return ResponseEntity.ok(serviceService.updateService(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteService(@PathVariable Long id) {
        serviceService.deleteService(id);
        return ResponseEntity.noContent().build();
    }

    // ── Upload image ──────────────────────────────────────────────────────────
    // POST /api/services/{id}/image  — retourne ServiceDTO
    @PostMapping("/{id}/image")
    public ResponseEntity<?> uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) throws IOException {

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Le fichier doit être une image (JPG, PNG, WEBP)."));
        }
        if (file.getSize() > 900 * 1024) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "L'image ne doit pas dépasser 900 KB. Veuillez compresser l'image avant l'envoi."));
        }

        ServiceDTO updated = serviceService.uploadImage(id, file);
        return ResponseEntity.ok(updated);
    }

    // ── Récupérer l'image (bytes) ─────────────────────────────────────────────
    // GET /api/services/{id}/image  — utilisé directement dans <img src="...">
    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> getImage(@PathVariable Long id) {
        byte[] image = serviceService.getImage(id);

        if (image == null || image.length == 0) {
            return ResponseEntity.notFound().build();
        }

        String imageType   = serviceService.getImageType(id);
        MediaType mediaType = MediaType.parseMediaType(
                imageType != null ? imageType : MediaType.IMAGE_JPEG_VALUE);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .body(image);
    }
}