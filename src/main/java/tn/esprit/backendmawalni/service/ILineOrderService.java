package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.LineOrderDTO;
import java.util.List;

public interface ILineOrderService {

    LineOrderDTO createLineOrder(LineOrderDTO dto);
    LineOrderDTO getLineOrderById(Long id);
    List<LineOrderDTO> getAllLineOrders();
    List<LineOrderDTO> getLineOrdersByCommandId(Long commandId);
    List<LineOrderDTO> getLineOrdersByServiceId(Long serviceId);
    LineOrderDTO updateLineOrder(Long id, LineOrderDTO dto);
    void deleteLineOrder(Long id);
}