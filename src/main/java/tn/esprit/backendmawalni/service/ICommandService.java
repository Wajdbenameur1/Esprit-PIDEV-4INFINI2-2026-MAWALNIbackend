package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.entities.Command;
import java.util.List;

public interface ICommandService {
    Command createCommand(Command command);
    Command getCommandById(Long id);
    List<Command> getAllCommands();
    Command updateCommand(Long id, Command command);
    void deleteCommand(Long id);
}