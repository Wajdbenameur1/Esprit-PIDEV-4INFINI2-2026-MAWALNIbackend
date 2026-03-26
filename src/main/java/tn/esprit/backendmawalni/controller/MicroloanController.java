package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.MicroloanRequestDTO;
import tn.esprit.backendmawalni.dto.MicroloanResponseDTO;
import tn.esprit.backendmawalni.service.MicroloanService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/microloans")
@RequiredArgsConstructor
public class MicroloanController {

    private final MicroloanService microloanService;

    // ── ADMIN : tous les prêts ────────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<List<MicroloanResponseDTO>> getAllMicroloans() {
        return ResponseEntity.ok(microloanService.getAll());
    }

    // ── CLIENT : uniquement les prêts de l'utilisateur connecté (depuis JWT) ──
    @GetMapping("/my")
    public ResponseEntity<?> getMyLoans() {
        String email = currentEmail();
        if (email == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Authentication required."));

        return ResponseEntity.ok(microloanService.getByUserEmail(email));
    }

    // ── GET ONE ───────────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<MicroloanResponseDTO> getMicroloan(@PathVariable Long id) {
        return ResponseEntity.ok(microloanService.getById(id));
    }

    // ── PHASE 1 : client soumet montant + durée ───────────────────────────────
    @PostMapping("/request")
    public ResponseEntity<?> submitRequest(@RequestBody MicroloanRequestDTO dto) {
        try {
            String email = currentEmail();
            if (email == null)
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Authentication required."));

            MicroloanResponseDTO created = microloanService.submitRequest(dto, email);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── PHASE 2a : admin approuve + fixe le taux ─────────────────────────────
    @PatchMapping("/{id}/approve")
    public ResponseEntity<?> approveLoan(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        try {
            Double rate = Double.parseDouble(body.get("interestRate").toString());
            return ResponseEntity.ok(microloanService.approveLoan(id, rate));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── PHASE 2b : admin rejette ──────────────────────────────────────────────
    @PatchMapping("/{id}/reject")
    public ResponseEntity<?> rejectLoan(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(microloanService.rejectLoan(id));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── PHASE 3 : client confirme plan + assurance ────────────────────────────
    @PutMapping("/{id}/confirm-plan")
    public ResponseEntity<?> confirmPlan(
            @PathVariable Long id,
            @RequestBody MicroloanRequestDTO dto) {
        try {
            return ResponseEntity.ok(microloanService.confirmPlan(id, dto));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ── ADMIN : create complet ────────────────────────────────────────────────
    @PostMapping
    public ResponseEntity<MicroloanResponseDTO> addMicroloan(@RequestBody MicroloanRequestDTO dto) {
        return new ResponseEntity<>(microloanService.create(dto), HttpStatus.CREATED);
    }

    // ── ADMIN : update ────────────────────────────────────────────────────────
    @PutMapping("/{id}")
    public ResponseEntity<MicroloanResponseDTO> updateMicroloan(
            @PathVariable Long id, @RequestBody MicroloanRequestDTO dto) {
        return ResponseEntity.ok(microloanService.update(id, dto));
    }

    // ── ADMIN : delete ────────────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMicroloan(@PathVariable Long id) {
        microloanService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── Helper ────────────────────────────────────────────────────────────────
    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()
                || "anonymousUser".equals(auth.getPrincipal()))
            return null;
        return auth.getName();
    }
}