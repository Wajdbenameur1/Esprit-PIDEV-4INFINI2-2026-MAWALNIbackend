package tn.esprit.backendmawalni.services.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.repositories.CommandRepository;
import tn.esprit.backendmawalni.services.ICommandService;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor  // ← IMPORTANT : Cette annotation doit être présente
public class CommandServiceImpl implements ICommandService {

    private final CommandRepository commandRepository;  // ← Doit être "final"

    @Override
    public Command createCommand(Command command) {
        command.setCreatedAt(LocalDateTime.now());
        return commandRepository.save(command);
    }

    @Override
    public Command getCommandById(Long id) {
        return commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found with id: " + id));
    }

    @Override
    public List<Command> getAllCommands() {
        return commandRepository.findAll();
    }

    @Override
    public Command updateCommand(Long id, Command command) {
        Command existingCommand = getCommandById(id);
        existingCommand.setAmount(command.getAmount());
        existingCommand.setStatus(command.getStatus());
        return commandRepository.save(existingCommand);
    }

    @Override
    public void deleteCommand(Long id) {
        commandRepository.deleteById(id);
    }
}