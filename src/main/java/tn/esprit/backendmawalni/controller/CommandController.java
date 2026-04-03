package tn.esprit.backendmawalni.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CommandDTO;
import tn.esprit.backendmawalni.service.ICommandService;
import java.util.List;

@RestController
@RequestMapping("/api/commands")
@CrossOrigin(origins = "*")
public class CommandController {

    private final ICommandService commandService;

    public CommandController(ICommandService commandService) {
        this.commandService = commandService;
    }

    @PostMapping
    public ResponseEntity<CommandDTO> createCommand(@RequestBody CommandDTO dto) {
        return new ResponseEntity<>(commandService.createCommand(dto), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommandDTO> getCommand(@PathVariable Long id) {
        return ResponseEntity.ok(commandService.getCommandById(id));
    }

    @GetMapping
    public ResponseEntity<List<CommandDTO>> getAllCommands() {
        return ResponseEntity.ok(commandService.getAllCommands());
    }

    @PutMapping("/{id}")
    public ResponseEntity<CommandDTO> updateCommand(
            @PathVariable Long id,
            @RequestBody CommandDTO dto) {
        return ResponseEntity.ok(commandService.updateCommand(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCommand(@PathVariable Long id) {
        commandService.deleteCommand(id);
        return ResponseEntity.noContent().build();
    }

    // ─── Info réduction promo 20% ─────────────────────────────────────────
    @GetMapping("/{id}/discount-info")
    public ResponseEntity<CommandDTO> getDiscountInfo(@PathVariable Long id) {
        return ResponseEntity.ok(commandService.getDiscountInfo(id));
    }
}