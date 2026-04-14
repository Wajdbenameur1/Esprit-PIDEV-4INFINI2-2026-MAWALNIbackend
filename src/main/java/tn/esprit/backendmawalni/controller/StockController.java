package tn.esprit.backendmawalni.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.RestockRequestDTO;
import tn.esprit.backendmawalni.dto.ServiceDTO;
import tn.esprit.backendmawalni.dto.StockResponseDTO;
import tn.esprit.backendmawalni.service.IServiceService;

import java.util.List;

@RestController
@RequestMapping("/api/stock")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class StockController {

    private final IServiceService iServiceService;

    @GetMapping("/{serviceId}")
    public ResponseEntity<StockResponseDTO> getStock(@PathVariable Long serviceId) {
        return ResponseEntity.ok(iServiceService.getStock(serviceId));
    }

    @GetMapping("/partner/{partnerEntrepriseId}")
    public ResponseEntity<List<StockResponseDTO>> getStockByPartner(@PathVariable Long partnerEntrepriseId) {
        return ResponseEntity.ok(iServiceService.getStockByPartner(partnerEntrepriseId));
    }

    @PatchMapping("/{serviceId}/restock")
    public ResponseEntity<ServiceDTO> restock(
            @PathVariable Long serviceId,
            @Valid @RequestBody RestockRequestDTO request) {
        return ResponseEntity.ok(iServiceService.restockService(serviceId, request));
    }
}
