package tn.esprit.backendmawalni.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.services.CommandService;

import java.util.List;

@RestController
@RequestMapping("/api/commands")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CommandController {

    private final CommandService commandService;

    /**
     * CREATE - Créer une nouvelle commande
     * POST /api/commands
     */
    @PostMapping
    public ResponseEntity<Command> createCommand(@RequestBody Command command) {
        Command created = commandService.createCommand(command);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    /**
     * READ - Récupérer une commande par ID
     * GET /api/commands/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Command> getCommandById(@PathVariable Long id) {
        Command command = commandService.getCommandById(id);
        return ResponseEntity.ok(command);
    }

    /**
     * READ - Récupérer toutes les commandes
     * GET /api/commands
     */
    @GetMapping
    public ResponseEntity<List<Command>> getAllCommands() {
        List<Command> commands = commandService.getAllCommands();
        return ResponseEntity.ok(commands);
    }

    /**
     * READ - Récupérer les commandes par utilisateur
     * GET /api/commands/user/{userId}
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Command>> getCommandsByUserId(@PathVariable Long userId) {
        List<Command> commands = commandService.getCommandsByUserId(userId);
        return ResponseEntity.ok(commands);
    }

    /**
     * READ - Récupérer les commandes par service
     * GET /api/commands/service/{serviceId}
     */
    @GetMapping("/service/{serviceId}")
    public ResponseEntity<List<Command>> getCommandsByServiceId(@PathVariable Long serviceId) {
        List<Command> commands = commandService.getCommandsByServiceId(serviceId);
        return ResponseEntity.ok(commands);
    }

    /**
     * READ - Récupérer les commandes par statut
     * GET /api/commands/status/{status}
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Command>> getCommandsByStatus(@PathVariable String status) {
        List<Command> commands = commandService.getCommandsByStatus(status);
        return ResponseEntity.ok(commands);
    }

    /**
     * UPDATE - Mettre à jour une commande
     * PUT /api/commands/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<Command> updateCommand(
            @PathVariable Long id,
            @RequestBody Command command) {
        Command updated = commandService.updateCommand(id, command);
        return ResponseEntity.ok(updated);
    }

    /**
     * DELETE - Supprimer une commande
     * DELETE /api/commands/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCommand(@PathVariable Long id) {
        commandService.deleteCommand(id);
        return ResponseEntity.noContent().build();
    }
}
