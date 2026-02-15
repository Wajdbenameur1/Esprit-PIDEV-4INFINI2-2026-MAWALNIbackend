package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.entities.Command;
import java.util.List;

public interface CommandService {

    // CREATE - Créer une commande
    Command createCommand(Command command);

    // READ - Lire par ID
    Command getCommandById(Long id);

    // READ - Lire toutes les commandes
    List<Command> getAllCommands();

    // READ - Lire par utilisateur
    List<Command> getCommandsByUserId(Long userId);

    // READ - Lire par service
    List<Command> getCommandsByServiceId(Long serviceId);

    // READ - Lire par statut
    List<Command> getCommandsByStatus(String status);

    // UPDATE - Modifier une commande
    Command updateCommand(Long id, Command command);

    // DELETE - Supprimer une commande
    void deleteCommand(Long id);
}