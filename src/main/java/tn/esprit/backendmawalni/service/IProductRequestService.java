package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.OfferResponseDTO;
import tn.esprit.backendmawalni.dto.ProductRequestDTO;

import java.util.List;

public interface IProductRequestService {

    // Client
    ProductRequestDTO createRequest(ProductRequestDTO dto);
    List<ProductRequestDTO> getRequestsByClient(Long userId);
    ProductRequestDTO getRequestById(Long id);
    ProductRequestDTO selectOffer(Long requestId, Long offerId);
    ProductRequestDTO chooseRelayPoint(Long requestId, String name, String address);
    ProductRequestDTO markAsPaid(Long requestId);
    byte[] generateInvoice(Long requestId);

    // Partner
    List<ProductRequestDTO> getRequestsBySector(String sector);
    OfferResponseDTO submitOffer(Long requestId, OfferResponseDTO dto);
    ProductRequestDTO markAsDelivered(Long requestId);
    List<OfferResponseDTO> getOffersByPartner(Long partnerEntrepriseId);
}
