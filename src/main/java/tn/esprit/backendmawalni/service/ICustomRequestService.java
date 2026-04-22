package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.CustomRequestDTO;
import tn.esprit.backendmawalni.dto.PartnerOfferDTO;
import tn.esprit.backendmawalni.dto.RelayPointDTO;

import java.time.LocalDate;
import java.util.List;

public interface ICustomRequestService {

    // Client
    CustomRequestDTO createRequest(CustomRequestDTO dto);
    List<CustomRequestDTO> getByClient(Long userId);
    CustomRequestDTO getById(Long id);
    CustomRequestDTO acceptOffer(Long requestId, Long offerId);
    CustomRequestDTO payAndStartDelivery(Long requestId);
    CustomRequestDTO chooseRelayPoint(Long requestId, String name, String address);
    List<RelayPointDTO> getRelayPoints();
    byte[] generateInvoice(Long requestId);

    // Partner
    List<CustomRequestDTO> getByPartner(Long partnerEntrepriseId);
    PartnerOfferDTO submitOffer(Long requestId, PartnerOfferDTO dto);
    CustomRequestDTO updateDeliveryStatus(Long requestId, String deliveryStatus, LocalDate estimatedDate, String notes);
}
