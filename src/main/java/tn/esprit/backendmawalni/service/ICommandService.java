package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.CommandDTO;
import tn.esprit.backendmawalni.dto.DiscountResponseDTO;
import tn.esprit.backendmawalni.dto.RelayPointDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ICommandService {

    CommandDTO createCommand(CommandDTO dto);
    CommandDTO getCommandById(Long id);
    List<CommandDTO> getAllCommands();
    List<CommandDTO> getCommandsByPartner(Long partnerEntrepriseId);
    CommandDTO updateCommand(Long id, CommandDTO dto);
    void deleteCommand(Long id);
    CommandDTO getDiscountInfo(Long id);

    List<DiscountResponseDTO> getDiscountOptions(Long commandId);
    CommandDTO applyDiscount(Long commandId, String option);

    // Livraison & Facture
    List<RelayPointDTO> getRelayPoints();
    CommandDTO chooseRelayPoint(Long commandId, String name, String address);
    CommandDTO updateDeliveryStatus(Long id, String status, LocalDate estimatedDate, String notes);
    byte[] generateInvoice(Long commandId);
}
