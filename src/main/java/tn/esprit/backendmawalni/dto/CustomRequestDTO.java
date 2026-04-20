package tn.esprit.backendmawalni.dto;

import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CustomRequestDTO {
    private Long          requestId;
    private String        title;
    private String        description;
    private String        status;
    private String        deliveryType;
    private String        deliveryStatus;
    private LocalDate     estimatedDeliveryDate;
    private String        deliveryNotes;
    private String        relayPointName;
    private String        relayPointAddress;
    private LocalDateTime createdAt;
    private Long          clientUserId;
    private String        clientName;
    private Long          acceptedOfferId;
    private int           totalQuantity;
    private List<RequestItemDTO>  items;
    private List<PartnerOfferDTO> offers;
}
