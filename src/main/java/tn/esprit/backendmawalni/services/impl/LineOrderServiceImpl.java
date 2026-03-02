package tn.esprit.backendmawalni.services.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.LineOrder;
import tn.esprit.backendmawalni.repositories.LineOrderRepository;
import tn.esprit.backendmawalni.services.ILineOrderService;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class LineOrderServiceImpl implements ILineOrderService {

    private final LineOrderRepository lineOrderRepository;

    @Override
    public LineOrder createLineOrder(LineOrder lineOrder) {
        log.info("Création d'une nouvelle ligne de commande");

        // Calculer le prix total (quantité * prix unitaire)
        if (lineOrder.getQuantity() != null && lineOrder.getUnitPrice() != null) {
            BigDecimal total = lineOrder.getUnitPrice()
                    .multiply(BigDecimal.valueOf(lineOrder.getQuantity()));
            lineOrder.setTotalPrice(total);
        }

        LineOrder savedLineOrder = lineOrderRepository.save(lineOrder);
        log.info("Ligne de commande créée avec succès, ID: {}", savedLineOrder.getLineOrderId());
        return savedLineOrder;
    }

    @Override
    public LineOrder getLineOrderById(Long id) {
        log.info("Récupération de la ligne de commande avec ID: {}", id);
        return lineOrderRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("Ligne de commande non trouvée avec l'ID: {}", id);
                    return new RuntimeException("LineOrder not found with id: " + id);
                });
    }

    @Override
    public List<LineOrder> getAllLineOrders() {
        log.info("Récupération de toutes les lignes de commande");
        List<LineOrder> lineOrders = lineOrderRepository.findAll();
        log.info("Nombre de lignes de commande trouvées: {}", lineOrders.size());
        return lineOrders;
    }

    @Override
    public List<LineOrder> getLineOrdersByCommandId(Long commandId) {
        log.info("Récupération des lignes de commande pour la commande ID: {}", commandId);

        // ← LIGNE CORRIGÉE : on utilise le nom réel de la méthode du repository
        List<LineOrder> lineOrders = lineOrderRepository.findByCommandCommandId(commandId);

        log.info("Nombre de lignes de commande trouvées: {}", lineOrders.size());
        return lineOrders;
    }

    @Override
    public List<LineOrder> getLineOrdersByServiceId(Long serviceId) {
        log.info("Récupération des lignes de commande pour le service ID: {}", serviceId);

        // ← LIGNE CORRIGÉE : on utilise le nom réel de la méthode du repository
        List<LineOrder> lineOrders = lineOrderRepository.findByServiceServiceId(serviceId);

        log.info("Nombre de lignes de commande trouvées: {}", lineOrders.size());
        return lineOrders;
    }

    @Override
    public LineOrder updateLineOrder(Long id, LineOrder lineOrder) {
        log.info("Mise à jour de la ligne de commande avec ID: {}", id);
        LineOrder existingLineOrder = getLineOrderById(id);

        if (lineOrder.getQuantity() != null) {
            existingLineOrder.setQuantity(lineOrder.getQuantity());
        }
        if (lineOrder.getUnitPrice() != null) {
            existingLineOrder.setUnitPrice(lineOrder.getUnitPrice());
        }

        // Recalculer le prix total si quantité ou prix unitaire changent
        if (existingLineOrder.getQuantity() != null && existingLineOrder.getUnitPrice() != null) {
            BigDecimal total = existingLineOrder.getUnitPrice()
                    .multiply(BigDecimal.valueOf(existingLineOrder.getQuantity()));
            existingLineOrder.setTotalPrice(total);
        }

        LineOrder updatedLineOrder = lineOrderRepository.save(existingLineOrder);
        log.info("Ligne de commande mise à jour avec succès, ID: {}", updatedLineOrder.getLineOrderId());
        return updatedLineOrder;
    }

    @Override
    public void deleteLineOrder(Long id) {
        log.info("Suppression de la ligne de commande avec ID: {}", id);
        LineOrder lineOrder = getLineOrderById(id);
        lineOrderRepository.delete(lineOrder);
        log.info("Ligne de commande supprimée avec succès, ID: {}", id);
    }
}