package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.CommandDTO;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.entities.enums.CommandStatus;
import tn.esprit.backendmawalni.repository.CommandRepository;
import tn.esprit.backendmawalni.repository.ServiceRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ICommandService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommandServiceImpl implements ICommandService {

    private final CommandRepository commandRepository;
    private final UserRepository    userRepository;
    private final ServiceRepository serviceRepository;

    // ─── Mapping Entity → DTO ────────────────────────────────────────────────
    private CommandDTO toDTO(Command c) {
        return CommandDTO.builder()
                .commandId(c.getCommandId())
                .amount(c.getAmount())
                .status(c.getStatus() != null ? c.getStatus().name() : null)
                .createdAt(c.getCreatedAt())
                .userId(c.getUser()       != null ? c.getUser().getUserId()           : null)
                .serviceId(c.getService() != null ? c.getService().getServiceId()     : null)
                .userName(c.getUser()     != null ? c.getUser().getName()             : null)
                .serviceName(c.getService() != null ? c.getService().getNameService() : null)
                .build();
    }

    @Override
    public CommandDTO createCommand(CommandDTO dto) {
        log.info("Création d'une commande pour userId: {}", dto.getUserId());

        Command entity = new Command();
        entity.setCreatedAt(LocalDateTime.now());
        entity.setStatus(CommandStatus.PENDING);

        if (dto.getUserId() != null) {
            entity.setUser(userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found: " + dto.getUserId())));
        }
        if (dto.getServiceId() != null) {
            entity.setService(serviceRepository.findById(dto.getServiceId())
                    .orElseThrow(() -> new RuntimeException("Service not found: " + dto.getServiceId())));
        }

        // ── Règle promo 20% : si amount > 200 TND ────────────────────────────
        String  originalAmount     = dto.getAmount();
        double  amount             = Double.parseDouble(dto.getAmount());
        boolean discountApplied    = false;
        int     discountPercentage = 0;

        if (amount > 200.0) {
            double discounted  = Math.round(amount * 0.80 * 100.0) / 100.0;
            entity.setAmount(String.valueOf(discounted));
            discountApplied    = true;
            discountPercentage = 20;
            log.info("Promo 20% appliquée : {} → {} TND", amount, discounted);
        } else {
            entity.setAmount(dto.getAmount());
        }

        Command saved = commandRepository.save(entity);
        log.info("Commande créée, ID: {}", saved.getCommandId());

        // Construire le DTO de réponse avec les infos promo
        CommandDTO result = toDTO(saved);
        result.setDiscountApplied(discountApplied);
        result.setOriginalAmount(discountApplied ? originalAmount : null);
        result.setDiscountPercentage(discountApplied ? discountPercentage : null);
        return result;
    }

    @Override
    public CommandDTO getCommandById(Long id) {
        return toDTO(commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id)));
    }

    @Override
    public List<CommandDTO> getAllCommands() {
        return commandRepository.findAll()
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public CommandDTO updateCommand(Long id, CommandDTO dto) {
        Command existing = commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id));

        if (dto.getAmount() != null) existing.setAmount(dto.getAmount());
        if (dto.getStatus() != null) existing.setStatus(CommandStatus.valueOf(dto.getStatus()));

        return toDTO(commandRepository.save(existing));
    }

    @Override
    public void deleteCommand(Long id) {
        commandRepository.deleteById(id);
        log.info("Commande supprimée, ID: {}", id);
    }

    @Override
    public CommandDTO getDiscountInfo(Long id) {
        // Retourne les infos de la commande — le frontend affiche les champs promo
        return toDTO(commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id)));
    }
}