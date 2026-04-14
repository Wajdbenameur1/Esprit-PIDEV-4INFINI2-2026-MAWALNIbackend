package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.StockResponseDTO;

public interface IStockAlertService {
    void checkAndAlert(StockResponseDTO stockDTO, Long partnerEntrepriseId, String partnerName);
}
