package tn.esprit.backendmawalni.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CommandDTO;
import tn.esprit.backendmawalni.dto.DiscountResponseDTO;
import tn.esprit.backendmawalni.service.ICommandService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/commands")
@CrossOrigin(origins = "*")
public class CommandController {

    private final ICommandService commandService;

    public CommandController(ICommandService commandService) {
        this.commandService = commandService;
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<?> createCommand(@RequestBody CommandDTO dto) {
        try {
            return new ResponseEntity<>(commandService.createCommand(dto), HttpStatus.CREATED);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommandDTO> getCommand(@PathVariable Long id) {
        return ResponseEntity.ok(commandService.getCommandById(id));
    }

    @GetMapping
    public ResponseEntity<List<CommandDTO>> getAllCommands() {
        return ResponseEntity.ok(commandService.getAllCommands());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateCommand(@PathVariable Long id, @RequestBody CommandDTO dto) {
        try {
            return ResponseEntity.ok(commandService.updateCommand(id, dto));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCommand(@PathVariable Long id) {
        commandService.deleteCommand(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/discount-info")
    public ResponseEntity<CommandDTO> getDiscountInfo(@PathVariable Long id) {
        return ResponseEntity.ok(commandService.getDiscountInfo(id));
    }

    // ── Options de remise ─────────────────────────────────────────────────────
    @GetMapping("/{id}/discount-options")
    public ResponseEntity<?> getDiscountOptions(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(commandService.getDiscountOptions(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ── Appliquer la remise choisie ───────────────────────────────────────────
    @PostMapping("/{id}/apply-discount")
    public ResponseEntity<?> applyDiscount(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            String option = body.get("option");
            return ResponseEntity.ok(commandService.applyDiscount(id, option));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ── Calcul promo/remise AVANT création ────────────────────────────────────
    // POST /api/commands/calculate-promo
    // Body : [{ serviceId, serviceName, unitPrice, qty }, ...]
    // Retourne : { subtotal, remiseApplied, cheapestItemName, discountRemise,
    //              promoApplied, discountPromo, total }
    @PostMapping("/calculate-promo")
    public ResponseEntity<Map<String, Object>> calculatePromo(
            @RequestBody List<Map<String, Object>> items) {

        // ── Sous-total brut ──────────────────────────────────────────────────
        double subtotal = 0;
        for (Map<String, Object> item : items) {
            double unitPrice = toDouble(item.get("unitPrice"));
            int    qty       = toInt(item.get("qty"));
            subtotal += unitPrice * qty;
        }

        // ── Remise 1 : >= 3 services -> 50% sur le moins cher ───────────────
        boolean remiseApplied    = false;
        String  cheapestItemName = "";
        double  discountRemise   = 0.0;

        if (items.size() >= 3) {
            Map<String, Object> cheapest = items.stream()
                    .min((a, b) -> Double.compare(toDouble(a.get("unitPrice")),
                            toDouble(b.get("unitPrice"))))
                    .orElse(null);
            if (cheapest != null) {
                remiseApplied    = true;
                cheapestItemName = String.valueOf(cheapest.getOrDefault("serviceName", ""));
                discountRemise   = Math.round(toDouble(cheapest.get("unitPrice")) * 0.50 * 100.0) / 100.0;
            }
        }

        double afterRemise = subtotal - discountRemise;

        // ── Remise 2 : total > 200 TND -> 20% ───────────────────────────────
        boolean promoApplied  = false;
        double  discountPromo = 0.0;

        if (afterRemise > 200.0) {
            promoApplied  = true;
            discountPromo = Math.round(afterRemise * 0.20 * 100.0) / 100.0;
        }

        double total = Math.round((afterRemise - discountPromo) * 100.0) / 100.0;

        return ResponseEntity.ok(Map.of(
                "subtotal",         Math.round(subtotal * 100.0) / 100.0,
                "remiseApplied",    remiseApplied,
                "cheapestItemName", cheapestItemName,
                "discountRemise",   discountRemise,
                "promoApplied",     promoApplied,
                "discountPromo",    discountPromo,
                "total",            total
        ));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private double toDouble(Object val) {
        if (val == null) return 0.0;
        try { return Double.parseDouble(val.toString()); }
        catch (NumberFormatException e) { return 0.0; }
    }

    private int toInt(Object val) {
        if (val == null) return 0;
        try { return Integer.parseInt(val.toString()); }
        catch (NumberFormatException e) { return 0; }
    }
}