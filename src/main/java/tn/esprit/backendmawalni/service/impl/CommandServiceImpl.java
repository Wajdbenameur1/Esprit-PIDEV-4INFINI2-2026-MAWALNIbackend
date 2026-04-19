package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.CommandDTO;
import tn.esprit.backendmawalni.dto.DiscountResponseDTO;
import tn.esprit.backendmawalni.dto.StockResponseDTO;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.entities.LineOrder;
import tn.esprit.backendmawalni.service.IStockAlertService;
import tn.esprit.backendmawalni.service.IServiceService;
import tn.esprit.backendmawalni.entities.enums.CommandStatus;
import tn.esprit.backendmawalni.repository.CommandRepository;
import tn.esprit.backendmawalni.repository.LineOrderRepository;
import tn.esprit.backendmawalni.repository.ServiceRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ICommandService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommandServiceImpl implements ICommandService {

    private final CommandRepository   commandRepository;
    private final UserRepository      userRepository;
    private final ServiceRepository   serviceRepository;
    private final LineOrderRepository lineOrderRepository;
    private final IServiceService     iServiceService;
    private final IStockAlertService  iStockAlertService;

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
                .discountApplied(c.isDiscountApplied())
                .discountOption(c.getDiscountOption())
                .originalTotal(c.getOriginalTotal())
                .build();
    }

    @Override
    public CommandDTO createCommand(CommandDTO dto) {
        log.info("Création d'une commande pour userId={}, serviceId={}", dto.getUserId(), dto.getServiceId());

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
        entity.setAmount(dto.getAmount());

        Command saved = commandRepository.save(entity);
        log.info("Commande créée ID={}, montant={}", saved.getCommandId(), saved.getAmount());
        return toDTO(saved);
    }

    @Override
    public CommandDTO getCommandById(Long id) {
        return toDTO(commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id)));
    }

    @Override
    public List<CommandDTO> getAllCommands() {
        return commandRepository.findAll().stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public CommandDTO updateCommand(Long id, CommandDTO dto) {
        Command existing = commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id));

        if (dto.getAmount() != null) existing.setAmount(dto.getAmount());

        if (dto.getStatus() != null) {
            tn.esprit.backendmawalni.entities.enums.CommandStatus newStatus =
                    tn.esprit.backendmawalni.entities.enums.CommandStatus.valueOf(dto.getStatus());

            // ── Vérification stock à la confirmation ──────────────────────────
            if (newStatus == tn.esprit.backendmawalni.entities.enums.CommandStatus.CONFIRMED) {
                List<LineOrder> lines = lineOrderRepository.findByCommandCommandId(id);
                for (LineOrder line : lines) {
                    StockResponseDTO stock = iServiceService.getStock(line.getService().getServiceId());
                    if (stock.getStockRestant() < line.getQuantity()) {
                        throw new IllegalStateException(
                                "Stock insuffisant pour : " + stock.getServiceName()
                                + ". Disponible : " + stock.getStockRestant()
                                + ", demandé : " + line.getQuantity());
                    }
                }
                existing.setStatus(newStatus);
                Command saved = commandRepository.save(existing);

                // ── Alertes stock après confirmation ──────────────────────────
                for (LineOrder line : lines) {
                    StockResponseDTO stock = iServiceService.getStock(line.getService().getServiceId());
                    tn.esprit.backendmawalni.entities.PartnerEntreprise pe =
                            line.getService().getPartnerEntreprise();
                    if (pe != null) {
                        iStockAlertService.checkAndAlert(stock, pe.getPartnerEntrepriseId(),
                                pe.getIdentification());
                    }
                }
                return toDTO(saved);
            }

            existing.setStatus(newStatus);
        }

        return toDTO(commandRepository.save(existing));
    }

    @Override
    public void deleteCommand(Long id) {
        commandRepository.deleteById(id);
        log.info("Commande supprimée ID={}", id);
    }

    @Override
    public CommandDTO getDiscountInfo(Long id) {
        Command c = commandRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Command not found: " + id));
        CommandDTO dto = toDTO(c);
        double amount = parseOrZero(c.getAmount());
        if (amount > 200.0) {
            dto.setDiscountApplied(true);
            dto.setOriginalAmount(c.getAmount());
            dto.setDiscountPercentage(20);
        }
        return dto;
    }

    // ── Calcul des options de remise ──────────────────────────────────────────
    @Override
    public List<DiscountResponseDTO> getDiscountOptions(Long commandId) {
        Command command = commandRepository.findById(commandId)
                .orElseThrow(() -> new RuntimeException("Command not found: " + commandId));

        double total = parseOrZero(command.getAmount());
        if (total <= 200.0) {
            throw new IllegalArgumentException("Le total de la commande doit dépasser 200 DT pour bénéficier d'une remise.");
        }

        List<DiscountResponseDTO> options = new ArrayList<>();

    // Option A : -20% sur le total
        double savedA      = Math.round(total * 0.20 * 100.0) / 100.0;
        double discountedA = Math.round((total - savedA) * 100.0) / 100.0;
        options.add(DiscountResponseDTO.builder()
                .option("A")
                .originalTotal(total)
                .discountedTotal(discountedA)
                .savedAmount(savedA)
                .description("Réduction de 20% sur le montant total de la commande")
                .build());

        // Option B : -50% sur le 3ème article le moins cher (tri ASC par prix unitaire, index 2)
        List<LineOrder> lines = lineOrderRepository.findByCommandCommandId(commandId);
        if (lines.size() >= 3) {
            LineOrder thirdCheapest = lines.stream()
                    .sorted(Comparator.comparing(l -> l.getUnitPrice()))
                    .collect(Collectors.toList())
                    .get(2);
            double thirdPrice = thirdCheapest.getUnitPrice().doubleValue();
            double savedB     = Math.round(thirdPrice * 0.50 * 100.0) / 100.0;
            double discountedB = Math.round((total - savedB) * 100.0) / 100.0;
            String itemName   = thirdCheapest.getService() != null ? thirdCheapest.getService().getNameService() : "article";
            options.add(DiscountResponseDTO.builder()
                    .option("B")
                    .originalTotal(total)
                    .discountedTotal(discountedB)
                    .savedAmount(savedB)
                    .description("Réduction de 50% sur le 3ème article le moins cher : " + itemName)
                    .build());
        } else {
            // Moins de 3 articles — Option B non disponible
            options.add(DiscountResponseDTO.builder()
                    .option("B")
                    .originalTotal(total)
                    .discountedTotal(total)
                    .savedAmount(0)
                    .description("Option B non disponible (nécessite au moins 3 articles dans la commande)")
                    .build());
        }

        return options;
    }

    // ── Application de la remise choisie ─────────────────────────────────────
    @Override
    @Transactional
    public CommandDTO applyDiscount(Long commandId, String option) {
        Command command = commandRepository.findById(commandId)
                .orElseThrow(() -> new RuntimeException("Command not found: " + commandId));

        if (command.isDiscountApplied()) {
            throw new IllegalStateException("Une remise a déjà été appliquée à cette commande.");
        }

        double total = parseOrZero(command.getAmount());
        if (total <= 200.0) {
            throw new IllegalArgumentException("Le total doit dépasser 200 DT pour bénéficier d'une remise.");
        }

        double newTotal;
        if ("A".equalsIgnoreCase(option)) {
            // Option A : -20% sur le total
            newTotal = Math.round(total * 0.80 * 100.0) / 100.0;
        } else if ("B".equalsIgnoreCase(option)) {
            // Option B : -50% sur le 3ème article le moins cher (tri ASC, index 2)
            List<LineOrder> lines = lineOrderRepository.findByCommandCommandId(commandId);
            if (lines.size() < 3) {
                throw new IllegalStateException("Option B nécessite au moins 3 articles dans la commande.");
            }
            LineOrder thirdCheapest = lines.stream()
                    .sorted(Comparator.comparing(l -> l.getUnitPrice()))
                    .collect(Collectors.toList())
                    .get(2);
            double savedB = Math.round(thirdCheapest.getUnitPrice().doubleValue() * 0.50 * 100.0) / 100.0;
            newTotal = Math.round((total - savedB) * 100.0) / 100.0;
        } else {
            throw new IllegalArgumentException("Option invalide. Choisir 'A' ou 'B'.");
        }

        command.setOriginalTotal(total);
        command.setDiscountApplied(true);
        command.setDiscountOption(option.toUpperCase());
        command.setAmount(String.format(java.util.Locale.US, "%.2f", newTotal));

        log.info("Remise {} appliquée sur commande {}. {} → {} DT", option, commandId, total, newTotal);
        return toDTO(commandRepository.save(command));
    }

    private double parseOrZero(String val) {
        if (val == null || val.isBlank()) return 0.0;
        try { return Double.parseDouble(val); }
        catch (NumberFormatException e) { return 0.0; }
    }
}
