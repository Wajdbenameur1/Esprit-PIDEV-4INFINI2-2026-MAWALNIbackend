package tn.esprit.backendmawalni.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.services.CreditPackService;

import java.util.List;

@RestController
@RequestMapping("/api/credit-packs")
public class CreditPackController {

    private final CreditPackService creditPackService;

    public CreditPackController(CreditPackService creditPackService) {
        this.creditPackService = creditPackService;
    }

    @GetMapping
    public ResponseEntity<List<CreditPack>> getAll() {
        return ResponseEntity.ok(creditPackService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CreditPack> getById(@PathVariable Long id) {
        return ResponseEntity.ok(creditPackService.getById(id));
    }

    @PostMapping
    public ResponseEntity<CreditPack> create(@RequestBody CreditPack pack) {
        CreditPack created = creditPackService.create(pack);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CreditPack> update(@PathVariable Long id, @RequestBody CreditPack pack) {
        CreditPack updated = creditPackService.update(id, pack);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        creditPackService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
