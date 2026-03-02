package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.LineOrder;
import tn.esprit.backendmawalni.entities.Payment;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;
import tn.esprit.backendmawalni.service.ILineOrderService;
import tn.esprit.backendmawalni.service.IPaymentService;

import java.util.List;

@RestController
@RequestMapping("/api/line-orders")
@CrossOrigin(origins = "*")
public class LineOrderController {

    private final ILineOrderService lineOrderService;

    public LineOrderController(ILineOrderService lineOrderService) {
        this.lineOrderService = lineOrderService;
    }

    @PostMapping
    public ResponseEntity<LineOrder> createLineOrder(@Valid @RequestBody LineOrder lineOrder) {
        return new ResponseEntity<>(lineOrderService.createLineOrder(lineOrder), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<LineOrder> getLineOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(lineOrderService.getLineOrderById(id));
    }

    @GetMapping
    public ResponseEntity<List<LineOrder>> getAllLineOrders() {
        return ResponseEntity.ok(lineOrderService.getAllLineOrders());
    }

    @GetMapping("/command/{commandId}")
    public ResponseEntity<List<LineOrder>> getLineOrdersByCommandId(@PathVariable Long commandId) {
        return ResponseEntity.ok(lineOrderService.getLineOrdersByCommandId(commandId));
    }

    @GetMapping("/service/{serviceId}")
    public ResponseEntity<List<LineOrder>> getLineOrdersByServiceId(@PathVariable Long serviceId) {
        return ResponseEntity.ok(lineOrderService.getLineOrdersByServiceId(serviceId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LineOrder> updateLineOrder(
            @PathVariable Long id,
            @Valid @RequestBody LineOrder lineOrder) {
        return ResponseEntity.ok(lineOrderService.updateLineOrder(id, lineOrder));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLineOrder(@PathVariable Long id) {
        lineOrderService.deleteLineOrder(id);
        return ResponseEntity.noContent().build();
    }


    
}