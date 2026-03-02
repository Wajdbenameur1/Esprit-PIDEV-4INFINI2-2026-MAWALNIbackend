package tn.esprit.backendmawalni.services;

import tn.esprit.backendmawalni.entities.LineOrder;
import java.util.List;

public interface ILineOrderService {

    // CREATE
    LineOrder createLineOrder(LineOrder lineOrder);

    // READ
    LineOrder getLineOrderById(Long id);
    List<LineOrder> getAllLineOrders();
    List<LineOrder> getLineOrdersByCommandId(Long commandId);
    List<LineOrder> getLineOrdersByServiceId(Long serviceId);

    // UPDATE
    LineOrder updateLineOrder(Long id, LineOrder lineOrder);

    // DELETE
    void deleteLineOrder(Long id);
}