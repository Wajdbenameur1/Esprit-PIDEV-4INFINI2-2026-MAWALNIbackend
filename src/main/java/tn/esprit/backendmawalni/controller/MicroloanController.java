package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.MicroloanRequestDTO;
import tn.esprit.backendmawalni.dto.MicroloanResponseDTO;
import tn.esprit.backendmawalni.service.MicroloanService;

import java.util.List;

@RestController
@RequestMapping("/api/microloans")
@RequiredArgsConstructor
public class MicroloanController {

    private final MicroloanService microloanService;

    // GET ALL
    @GetMapping
    public ResponseEntity<List<MicroloanResponseDTO>> getAllMicroloans() {
        return ResponseEntity.ok(microloanService.getAll());
    }

    // GET ONE
    @GetMapping("/{id}")
    public ResponseEntity<MicroloanResponseDTO> getMicroloan(@PathVariable Long id) {
        return ResponseEntity.ok(microloanService.getById(id));
    }

    // CREATE / ADD
    @PostMapping
    public ResponseEntity<MicroloanResponseDTO> addMicroloan(
            @RequestBody MicroloanRequestDTO dto) {
        MicroloanResponseDTO created = microloanService.create(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<MicroloanResponseDTO> updateMicroloan(
            @PathVariable Long id,
            @RequestBody MicroloanRequestDTO dto) {
        MicroloanResponseDTO updated = microloanService.update(id, dto);
        return ResponseEntity.ok(updated);
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMicroloan(@PathVariable Long id) {
        microloanService.delete(id);
        return ResponseEntity.noContent().build();
    }
}