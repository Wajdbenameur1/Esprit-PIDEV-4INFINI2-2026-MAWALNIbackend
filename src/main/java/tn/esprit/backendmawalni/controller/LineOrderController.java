package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.LineOrderDTO;
import tn.esprit.backendmawalni.service.ILineOrderService;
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
    public ResponseEntity<LineOrderDTO> createLineOrder(@Valid @RequestBody LineOrderDTO dto) {
        return new ResponseEntity<>(lineOrderService.createLineOrder(dto), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<LineOrderDTO> getLineOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(lineOrderService.getLineOrderById(id));
    }

    @GetMapping
    public ResponseEntity<List<LineOrderDTO>> getAllLineOrders() {
        return ResponseEntity.ok(lineOrderService.getAllLineOrders());
    }

    @GetMapping("/command/{commandId}")
    public ResponseEntity<List<LineOrderDTO>> getLineOrdersByCommandId(@PathVariable Long commandId) {
        return ResponseEntity.ok(lineOrderService.getLineOrdersByCommandId(commandId));
    }

    @GetMapping("/service/{serviceId}")
    public ResponseEntity<List<LineOrderDTO>> getLineOrdersByServiceId(@PathVariable Long serviceId) {
        return ResponseEntity.ok(lineOrderService.getLineOrdersByServiceId(serviceId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LineOrderDTO> updateLineOrder(
            @PathVariable Long id,
            @RequestBody LineOrderDTO dto) {
        return ResponseEntity.ok(lineOrderService.updateLineOrder(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLineOrder(@PathVariable Long id) {
        lineOrderService.deleteLineOrder(id);
        return ResponseEntity.noContent().build();
    }
}