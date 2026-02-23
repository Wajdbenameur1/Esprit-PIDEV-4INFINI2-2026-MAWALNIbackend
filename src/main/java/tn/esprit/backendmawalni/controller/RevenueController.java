package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Revenue;
import tn.esprit.backendmawalni.service.ExpensesService;

import java.util.List;

@RestController
@RequestMapping("/api/revenues")
@RequiredArgsConstructor
public class RevenueController {

    private final ExpensesService.RevenueService service;

    // ─── GET ALL ───
    @GetMapping
    public ResponseEntity<List<Revenue>> getAll() {
        List<Revenue> revenues = service.getAll();
        return ResponseEntity.ok(revenues);
    }

    // ─── GET BY ID ───
    @GetMapping("/{id}")
    public ResponseEntity<Revenue> getById(@PathVariable Long id) {
        Revenue revenue = service.getById(id);
        if (revenue != null) {
            return ResponseEntity.ok(revenue);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── CREATE ───
    @PostMapping
    public ResponseEntity<Revenue> create(@RequestBody Revenue revenue) {
        Revenue created = service.create(revenue);
        return ResponseEntity.status(201).body(created);
    }

    // ─── UPDATE ───
    @PutMapping("/{id}")
    public ResponseEntity<Revenue> update(@PathVariable Long id, @RequestBody Revenue revenue) {
        Revenue updated = service.update(id, revenue);
        if (updated != null) {
            return ResponseEntity.ok(updated);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── DELETE ───
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        boolean deleted = service.delete(id);
        if (deleted) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
