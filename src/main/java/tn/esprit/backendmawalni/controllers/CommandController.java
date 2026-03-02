package tn.esprit.backendmawalni.controllers;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.services.ICommandService;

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
    public ResponseEntity<Command> createCommand(@Valid @RequestBody Command command) {
        return new ResponseEntity<>(commandService.createCommand(command), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Command> getCommand(@PathVariable Long id) {
        return ResponseEntity.ok(commandService.getCommandById(id));
    }

    @GetMapping
    public ResponseEntity<List<Command>> getAllCommands() {
        return ResponseEntity.ok(commandService.getAllCommands());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Command> updateCommand(
            @PathVariable Long id,
            @Valid @RequestBody Command command) {
        return ResponseEntity.ok(commandService.updateCommand(id, command));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCommand(@PathVariable Long id) {
        commandService.deleteCommand(id);
        return ResponseEntity.noContent().build();
    }
}