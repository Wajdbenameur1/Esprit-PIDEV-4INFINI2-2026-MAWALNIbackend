package tn.esprit.backendmawalni.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.StockAlertDTO;
import tn.esprit.backendmawalni.dto.StockResponseDTO;
import tn.esprit.backendmawalni.service.IStockAlertService;

@Service
@Slf4j
public class StockAlertServiceImpl implements IStockAlertService {

    @Override
    public void checkAndAlert(StockResponseDTO stockDTO, Long partnerEntrepriseId, String partnerName) {
        if (stockDTO.isLowStock()) {
            StockAlertDTO alert = new StockAlertDTO(
                    stockDTO.getServiceId(),
                    stockDTO.getServiceName(),
                    stockDTO.getStockRestant(),
                    partnerEntrepriseId,
                    partnerName,
                    "⚠ Stock faible : seulement " + stockDTO.getStockRestant()
                            + " unités restantes pour « " + stockDTO.getServiceName() + " »"
            );
            log.warn("[STOCK ALERT] {}", alert.getMessage());
        }
    }
}
