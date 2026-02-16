package tn.esprit.backendmawalni.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.LineOrder;
import tn.esprit.backendmawalni.services.ILineOrderService;
import java.util.List;

@RestController
@RequestMapping("/api/line-orders")
@CrossOrigin(origins = "*")
public class LineOrderController {

    private final ILineOrderService lineOrderService;

    // ← CONSTRUCTEUR MANUEL AJOUTÉ
    public LineOrderController(ILineOrderService lineOrderService) {
        this.lineOrderService = lineOrderService;
    }

    /**
     * CREATE - Créer une nouvelle ligne de commande
     * POST /api/line-orders
     */
    @PostMapping
    public ResponseEntity<LineOrder> createLineOrder(@RequestBody LineOrder lineOrder) {
        LineOrder created = lineOrderService.createLineOrder(lineOrder);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    /**
     * READ - Récupérer une ligne de commande par ID
     * GET /api/line-orders/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<LineOrder> getLineOrderById(@PathVariable Long id) {
        LineOrder lineOrder = lineOrderService.getLineOrderById(id);
        return ResponseEntity.ok(lineOrder);
    }

    /**
     * READ - Récupérer toutes les lignes de commande
     * GET /api/line-orders
     */
    @GetMapping
    public ResponseEntity<List<LineOrder>> getAllLineOrders() {
        List<LineOrder> lineOrders = lineOrderService.getAllLineOrders();
        return ResponseEntity.ok(lineOrders);
    }

    /**
     * READ - Récupérer les lignes de commande par commande
     * GET /api/line-orders/command/{commandId}
     */
    @GetMapping("/command/{commandId}")
    public ResponseEntity<List<LineOrder>> getLineOrdersByCommandId(@PathVariable Long commandId) {
        List<LineOrder> lineOrders = lineOrderService.getLineOrdersByCommandId(commandId);
        return ResponseEntity.ok(lineOrders);
    }

    /**
     * READ - Récupérer les lignes de commande par service
     * GET /api/line-orders/service/{serviceId}
     */
    @GetMapping("/service/{serviceId}")
    public ResponseEntity<List<LineOrder>> getLineOrdersByServiceId(@PathVariable Long serviceId) {
        List<LineOrder> lineOrders = lineOrderService.getLineOrdersByServiceId(serviceId);
        return ResponseEntity.ok(lineOrders);
    }

    /**
     * UPDATE - Mettre à jour une ligne de commande
     * PUT /api/line-orders/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<LineOrder> updateLineOrder(
            @PathVariable Long id,
            @RequestBody LineOrder lineOrder) {
        LineOrder updated = lineOrderService.updateLineOrder(id, lineOrder);
        return ResponseEntity.ok(updated);
    }

    /**
     * DELETE - Supprimer une ligne de commande
     * DELETE /api/line-orders/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLineOrder(@PathVariable Long id) {
        lineOrderService.deleteLineOrder(id);
        return ResponseEntity.noContent().build();
    }
}