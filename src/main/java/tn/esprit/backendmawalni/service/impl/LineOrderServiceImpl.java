package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.LineOrderDTO;
import tn.esprit.backendmawalni.entities.LineOrder;
import tn.esprit.backendmawalni.repository.CommandRepository;
import tn.esprit.backendmawalni.repository.LineOrderRepository;
import tn.esprit.backendmawalni.repository.ServiceRepository;
import tn.esprit.backendmawalni.service.ILineOrderService;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LineOrderServiceImpl implements ILineOrderService {

    private final LineOrderRepository lineOrderRepository;
    private final CommandRepository   commandRepository;
    private final ServiceRepository   serviceRepository;

    // ─── Mapping Entity → DTO ────────────────────────────────────────────────
    private LineOrderDTO toDTO(LineOrder l) {
        return LineOrderDTO.builder()
                .lineOrderId(l.getLineOrderId())
                .quantity(l.getQuantity())
                .unitPrice(l.getUnitPrice())
                .totalPrice(l.getTotalPrice())
                .commandId(l.getCommand() != null ? l.getCommand().getCommandId() : null)
                .serviceId(l.getService() != null ? l.getService().getServiceId() : null)
                .serviceName(l.getService() != null ? l.getService().getNameService() : null)
                .build();
    }

    // ─── Mapping DTO → Entity ────────────────────────────────────────────────
    private LineOrder toEntity(LineOrderDTO dto) {
        LineOrder l = new LineOrder();
        l.setQuantity(dto.getQuantity());
        l.setUnitPrice(dto.getUnitPrice());
        if (dto.getCommandId() != null) {
            l.setCommand(commandRepository.findById(dto.getCommandId())
                    .orElseThrow(() -> new RuntimeException("Command not found: " + dto.getCommandId())));
        }
        if (dto.getServiceId() != null) {
            l.setService(serviceRepository.findById(dto.getServiceId())
                    .orElseThrow(() -> new RuntimeException("Service not found: " + dto.getServiceId())));
        }
        return l;
    }

    private BigDecimal calculateTotal(Integer quantity, BigDecimal unitPrice) {
        if (quantity != null && unitPrice != null) {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
        return BigDecimal.ZERO;
    }

    @Override
    public LineOrderDTO createLineOrder(LineOrderDTO dto) {
        log.info("Création d'une ligne de commande");
        LineOrder entity = toEntity(dto);
        entity.setTotalPrice(calculateTotal(dto.getQuantity(), dto.getUnitPrice()));
        LineOrder saved = lineOrderRepository.save(entity);
        log.info("Ligne créée, ID: {}", saved.getLineOrderId());
        return toDTO(saved);
    }

    @Override
    public LineOrderDTO getLineOrderById(Long id) {
        return toDTO(lineOrderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("LineOrder not found: " + id)));
    }

    @Override
    public List<LineOrderDTO> getAllLineOrders() {
        return lineOrderRepository.findAll().stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<LineOrderDTO> getLineOrdersByCommandId(Long commandId) {
        return lineOrderRepository.findByCommandCommandId(commandId)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public List<LineOrderDTO> getLineOrdersByServiceId(Long serviceId) {
        return lineOrderRepository.findByServiceServiceId(serviceId)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    public LineOrderDTO updateLineOrder(Long id, LineOrderDTO dto) {
        LineOrder existing = lineOrderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("LineOrder not found: " + id));

        if (dto.getQuantity()  != null) existing.setQuantity(dto.getQuantity());
        if (dto.getUnitPrice() != null) existing.setUnitPrice(dto.getUnitPrice());

        existing.setTotalPrice(calculateTotal(existing.getQuantity(), existing.getUnitPrice()));
        return toDTO(lineOrderRepository.save(existing));
    }

    @Override
    public void deleteLineOrder(Long id) {
        LineOrder l = lineOrderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("LineOrder not found: " + id));
        lineOrderRepository.delete(l);
        log.info("Ligne supprimée, ID: {}", id);
    }
}