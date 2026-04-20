package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class OfferResponseDTO {
    private Long          offerId;
    private BigDecimal    proposedPrice;
    private LocalDate     estimatedDeliveryDate;
    private String        notes;
    private boolean       selected;
    private LocalDateTime createdAt;
    private Long          requestId;
    private Long          partnerEntrepriseId;
    private String        partnerName;
    private String        partnerSector;
}
