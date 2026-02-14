package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Expenses;
import tn.esprit.backendmawalni.services.ExpensesService;

import java.util.List;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
public class ExpensesController {

    private final ExpensesService service;

    // ─── GET ALL ───
    @GetMapping
    public ResponseEntity<List<Expenses>> getAll() {
        List<Expenses> expenses = service.getAll();
        return ResponseEntity.ok(expenses);
    }

    // ─── GET BY ID ───
    @GetMapping("/{id}")
    public ResponseEntity<Expenses> getById(@PathVariable Long id) {
        Expenses expense = service.getById(id);
        if (expense != null) {
            return ResponseEntity.ok(expense);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    // ─── CREATE ───
    @PostMapping
    public ResponseEntity<Expenses> create(@RequestBody Expenses expense) {
        Expenses created = service.create(expense);
        return ResponseEntity.status(201).body(created);
    }

    // ─── UPDATE ───
    @PutMapping("/{id}")
    public ResponseEntity<Expenses> update(@PathVariable Long id, @RequestBody Expenses expense) {
        Expenses updated = service.update(id, expense);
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
