package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ProductRequestDTO {
    private Long          requestId;
    private String        productName;
    private String        description;
    private Integer       quantity;
    private String        sector;
    private String        status;
    private String        deliveryType;
    private String        relayPointName;
    private String        relayPointAddress;
    private LocalDateTime createdAt;
    private Long          clientUserId;
    private String        clientName;
    private Long          selectedOfferId;
    private List<OfferResponseDTO> offers;
}
