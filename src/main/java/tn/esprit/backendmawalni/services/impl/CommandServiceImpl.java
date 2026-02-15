package tn.esprit.backendmawalni.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.repositories.CommandRepository;
import tn.esprit.backendmawalni.services.CommandService;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommandServiceImpl implements CommandService {

    private final CommandRepository commandRepository;

    /**
     * CREATE - Créer une nouvelle commande
     */
    @Override
    public Command createCommand(Command command) {
        log.info("Création d'une nouvelle commande");

        // Définir la date de création
        command.setCreatedAt(LocalDateTime.now());

        // Définir le statut par défaut
        if (command.getStatus() == null || command.getStatus().isEmpty()) {
            command.setStatus("PENDING");
        }

        // Sauvegarder et retourner
        Command savedCommand = commandRepository.save(command);
        log.info("Commande créée avec succès, ID: {}", savedCommand.getCommandId());

        return savedCommand;
    }

    /**
     * READ - Récupérer une commande par ID
     */
    @Override
    public Command getCommandById(Long id) {
        log.info("Récupération de la commande avec ID: {}", id);

        return commandRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Commande non trouvée avec l'ID: {}", id);
                    return new RuntimeException("Command not found with id: " + id);
                });
    }

    /**
     * READ - Récupérer toutes les commandes
     */
    @Override
    public List<Command> getAllCommands() {
        log.info("Récupération de toutes les commandes");

        List<Command> commands = commandRepository.findAll();
        log.info("Nombre de commandes trouvées: {}", commands.size());

        return commands;
    }

    /**
     * READ - Récupérer les commandes par utilisateur
     */
    @Override
    public List<Command> getCommandsByUserId(Long userId) {
        log.info("Récupération des commandes pour l'utilisateur ID: {}", userId);

        List<Command> commands = commandRepository.findByUserId(userId);
        log.info("Nombre de commandes trouvées pour l'utilisateur {}: {}", userId, commands.size());

        return commands;
    }

    /**
     * READ - Récupérer les commandes par service
     */
    @Override
    public List<Command> getCommandsByServiceId(Long serviceId) {
        log.info("Récupération des commandes pour le service ID: {}", serviceId);

        List<Command> commands = commandRepository.findByServiceId(serviceId);
        log.info("Nombre de commandes trouvées pour le service {}: {}", serviceId, commands.size());

        return commands;
    }

    /**
     * READ - Récupérer les commandes par statut
     */
    @Override
    public List<Command> getCommandsByStatus(String status) {
        log.info("Récupération des commandes avec le statut: {}", status);

        List<Command> commands = commandRepository.findByStatus(status);
        log.info("Nombre de commandes trouvées avec le statut {}: {}", status, commands.size());

        return commands;
    }

    /**
     * UPDATE - Mettre à jour une commande
     */
    @Override
    public Command updateCommand(Long id, Command command) {
        log.info("Mise à jour de la commande avec ID: {}", id);

        // Vérifier que la commande existe
        Command existingCommand = getCommandById(id);

        // Mettre à jour les champs
        if (command.getAmount() != null) {
            existingCommand.setAmount(command.getAmount());
        }

        if (command.getStatus() != null) {
            existingCommand.setStatus(command.getStatus());
        }

        // Sauvegarder et retourner
        Command updatedCommand = commandRepository.save(existingCommand);
        log.info("Commande mise à jour avec succès, ID: {}", updatedCommand.getCommandId());

        return updatedCommand;
    }

    /**
     * DELETE - Supprimer une commande
     */
    @Override
    public void deleteCommand(Long id) {
        log.info("Suppression de la commande avec ID: {}", id);

        // Vérifier que la commande existe
        Command command = getCommandById(id);

        // Supprimer
        commandRepository.delete(command);
        log.info("Commande supprimée avec succès, ID: {}", id);
    }
}