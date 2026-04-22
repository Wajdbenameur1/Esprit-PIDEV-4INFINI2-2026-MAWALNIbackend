package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.OfferResponseDTO;
import tn.esprit.backendmawalni.dto.ProductRequestDTO;
import tn.esprit.backendmawalni.service.IProductRequestService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/product-requests")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class ProductRequestController {

    private final IProductRequestService service;

    // ── Client ────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<?> create(@RequestBody ProductRequestDTO dto) {
        try {
            return new ResponseEntity<>(service.createRequest(dto), HttpStatus.CREATED);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/client/{userId}")
    public ResponseEntity<List<ProductRequestDTO>> getByClient(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getRequestsByClient(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductRequestDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getRequestById(id));
    }

    @PostMapping("/{id}/select-offer/{offerId}")
    public ResponseEntity<?> selectOffer(@PathVariable Long id, @PathVariable Long offerId) {
        try {
            return ResponseEntity.ok(service.selectOffer(id, offerId));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PatchMapping("/{id}/relay-point")
    public ResponseEntity<?> chooseRelayPoint(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(service.chooseRelayPoint(id, body.get("name"), body.get("address")));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<?> pay(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(service.markAsPaid(id));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/invoice")
    public ResponseEntity<byte[]> invoice(@PathVariable Long id) {
        try {
            byte[] pdf = service.generateInvoice(id);
            return ResponseEntity.ok()
                    .header("Content-Type", "application/pdf")
                    .header("Content-Disposition", "attachment; filename=\"demande-" + id + ".pdf\"")
                    .body(pdf);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(null);
        }
    }

    // ── Partner ───────────────────────────────────────────────────────────────

    @GetMapping("/sector/{sector}")
    public ResponseEntity<List<ProductRequestDTO>> getBySector(@PathVariable String sector) {
        return ResponseEntity.ok(service.getRequestsBySector(sector));
    }

    @PostMapping("/{id}/offers")
    public ResponseEntity<?> submitOffer(@PathVariable Long id, @RequestBody OfferResponseDTO dto) {
        try {
            return new ResponseEntity<>(service.submitOffer(id, dto), HttpStatus.CREATED);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/deliver")
    public ResponseEntity<?> markDelivered(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(service.markAsDelivered(id));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/partner/{partnerEntrepriseId}/offers")
    public ResponseEntity<List<OfferResponseDTO>> getOffersByPartner(@PathVariable Long partnerEntrepriseId) {
        return ResponseEntity.ok(service.getOffersByPartner(partnerEntrepriseId));
    }
}
