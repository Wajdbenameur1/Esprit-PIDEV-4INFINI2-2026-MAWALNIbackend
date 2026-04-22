package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CustomRequestDTO;
import tn.esprit.backendmawalni.dto.PartnerOfferDTO;
import tn.esprit.backendmawalni.dto.RelayPointDTO;
import tn.esprit.backendmawalni.service.ICustomRequestService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/custom-requests")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class CustomRequestController {

    private final ICustomRequestService service;

    // ── Client ────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<?> create(@RequestBody CustomRequestDTO dto) {
        try { return new ResponseEntity<>(service.createRequest(dto), HttpStatus.CREATED); }
        catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @GetMapping("/client/{userId}")
    public ResponseEntity<List<CustomRequestDTO>> getByClient(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getByClient(userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomRequestDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @PostMapping("/{id}/accept-offer/{offerId}")
    public ResponseEntity<?> acceptOffer(@PathVariable Long id, @PathVariable Long offerId) {
        try { return ResponseEntity.ok(service.acceptOffer(id, offerId)); }
        catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<?> pay(@PathVariable Long id) {
        try { return ResponseEntity.ok(service.payAndStartDelivery(id)); }
        catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PatchMapping("/{id}/relay-point")
    public ResponseEntity<?> chooseRelayPoint(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try { return ResponseEntity.ok(service.chooseRelayPoint(id, body.get("name"), body.get("address"))); }
        catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @GetMapping("/relay-points")
    public ResponseEntity<List<RelayPointDTO>> getRelayPoints() {
        return ResponseEntity.ok(service.getRelayPoints());
    }

    @GetMapping("/{id}/invoice")
    public ResponseEntity<byte[]> invoice(@PathVariable Long id) {
        try {
            byte[] pdf = service.generateInvoice(id);
            return ResponseEntity.ok()
                    .header("Content-Type", "application/pdf")
                    .header("Content-Disposition", "attachment; filename=\"custom-" + id + ".pdf\"")
                    .body(pdf);
        } catch (Exception e) { return ResponseEntity.status(500).body(null); }
    }

    // ── Partner ───────────────────────────────────────────────────────────────

    @GetMapping("/partner/{partnerEntrepriseId}")
    public ResponseEntity<List<CustomRequestDTO>> getByPartner(@PathVariable Long partnerEntrepriseId) {
        return ResponseEntity.ok(service.getByPartner(partnerEntrepriseId));
    }

    @PostMapping("/{id}/offers")
    public ResponseEntity<?> submitOffer(@PathVariable Long id, @RequestBody PartnerOfferDTO dto) {
        try { return new ResponseEntity<>(service.submitOffer(id, dto), HttpStatus.CREATED); }
        catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }

    @PatchMapping("/{id}/delivery-status")
    public ResponseEntity<?> updateDelivery(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            LocalDate date = body.get("estimatedDeliveryDate") != null ? LocalDate.parse(body.get("estimatedDeliveryDate")) : null;
            return ResponseEntity.ok(service.updateDeliveryStatus(id, body.get("deliveryStatus"), date, body.get("deliveryNotes")));
        } catch (Exception e) { return ResponseEntity.badRequest().body(Map.of("error", e.getMessage())); }
    }
}
