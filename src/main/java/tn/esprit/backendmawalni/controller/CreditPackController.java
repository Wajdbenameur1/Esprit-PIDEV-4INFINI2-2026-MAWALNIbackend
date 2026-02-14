package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.services.CreditPackService;

import java.util.List;

@RestController
@RequestMapping("/api/credit-packs")
@RequiredArgsConstructor
public class CreditPackController {

    private final CreditPackService creditPackService;

    // ─── GET ALL ───
    @GetMapping
    public ResponseEntity<List<CreditPack>> getAll() {
        List<CreditPack> packs = creditPackService.getAll();
        return ResponseEntity.ok(packs);
    }

    // ─── GET BY ID ───
    @GetMapping("/{id}")
    public ResponseEntity<CreditPack> getById(@PathVariable Long id) {
        CreditPack pack = creditPackService.getById(id);
        if (pack != null) {
            return ResponseEntity.ok(pack);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── CREATE ───
    @PostMapping
    public ResponseEntity<CreditPack> create(@RequestBody CreditPack pack) {
        CreditPack created = creditPackService.create(pack);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // ─── UPDATE ───
    @PutMapping("/{id}")
    public ResponseEntity<CreditPack> update(@PathVariable Long id, @RequestBody CreditPack pack) {
        CreditPack updated = creditPackService.update(id, pack);
        if (updated != null) {
            return ResponseEntity.ok(updated);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── DELETE ───
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        boolean deleted = creditPackService.delete(id);
        if (deleted) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
