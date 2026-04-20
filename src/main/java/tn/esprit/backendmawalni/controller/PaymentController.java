package tn.esprit.backendmawalni.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.PaymentDTO;
import tn.esprit.backendmawalni.dto.SupplierCardDTO;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;
import tn.esprit.backendmawalni.service.IPaymentService;
import tn.esprit.backendmawalni.service.ISupplierCardService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*")
public class PaymentController {

    private final IPaymentService      paymentService;
    private final ISupplierCardService supplierCardService;

    public PaymentController(IPaymentService paymentService,
                             ISupplierCardService supplierCardService) {
        this.paymentService      = paymentService;
        this.supplierCardService = supplierCardService;
    }

    // ── Création paiement (avec supplierCardId obligatoire) ───────────────────
    @PostMapping
    public ResponseEntity<?> createPayment(@RequestBody PaymentDTO dto) {
        try {
            return new ResponseEntity<>(paymentService.createPayment(dto), HttpStatus.CREATED);
        } catch (RuntimeException e) {
            String msg = e.getMessage() != null ? e.getMessage() : "Erreur";
            if (msg.equals("COMMAND_NOT_CONFIRMED"))
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Le paiement n'est pas autorisé : la commande n'a pas encore été confirmée par le partenaire."));
            if (msg.contains("existe déjà"))       return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", msg));
            if (msg.contains("Solde insuffisant")) return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(Map.of("error", msg));
            if (msg.contains("n'est pas active")) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", msg));
            return ResponseEntity.badRequest().body(Map.of("error", msg));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaymentDTO> getPaymentById(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }

    @GetMapping
    public ResponseEntity<List<PaymentDTO>> getAllPayments() {
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    @GetMapping("/partner/{partnerEntrepriseId}")
    public ResponseEntity<List<PaymentDTO>> getPaymentsByPartner(@PathVariable Long partnerEntrepriseId) {
        return ResponseEntity.ok(paymentService.getPaymentsByPartner(partnerEntrepriseId));
    }

    // ── Paiement par commande (404 silencieux si pas encore de paiement) ──────
    @GetMapping("/command/{commandId}")
    public ResponseEntity<?> getPaymentByCommandId(@PathVariable Long commandId) {
        try {
            return ResponseEntity.ok(paymentService.getPaymentByCommandId(commandId));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/transaction/{transactionId}")
    public ResponseEntity<PaymentDTO> getPaymentByTransactionId(@PathVariable String transactionId) {
        return ResponseEntity.ok(paymentService.getPaymentByTransactionId(transactionId));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<PaymentDTO>> getPaymentsByStatus(@PathVariable PaymentStatus status) {
        return ResponseEntity.ok(paymentService.getPaymentsByStatus(status));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updatePayment(@PathVariable Long id, @RequestBody PaymentDTO dto) {
        try {
            return ResponseEntity.ok(paymentService.updatePayment(id, dto));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<PaymentDTO> updatePaymentStatus(
            @PathVariable Long id,
            @RequestParam PaymentStatus status) {
        return ResponseEntity.ok(paymentService.updatePaymentStatus(id, status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePayment(@PathVariable Long id) {
        paymentService.deletePayment(id);
        return ResponseEntity.noContent().build();
    }

    // ── Cartes disponibles d'un user pour le frontend ─────────────────────────
    // GET /api/payments/cards/user/{userId}
    // Utilisé par le frontend pour afficher le dropdown de sélection de carte
    @GetMapping("/cards/user/{userId}")
    public ResponseEntity<?> getActiveCardsByUser(@PathVariable Long userId) {
        try {
            List<SupplierCardDTO> cards = supplierCardService.getCardsByUser(userId);
            // Filtrer uniquement les cartes ACTIVE
            List<SupplierCardDTO> activeCards = cards.stream()
                    .filter(c -> c.getStatus() != null
                            && c.getStatus().name().equals("ACTIVE"))
                    .toList();
            return ResponseEntity.ok(activeCards);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}