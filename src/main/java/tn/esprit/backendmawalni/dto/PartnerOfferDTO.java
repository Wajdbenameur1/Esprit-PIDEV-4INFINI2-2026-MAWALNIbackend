package tn.esprit.backendmawalni.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PartnerOfferDTO {
    private Long          offerId;
    private BigDecimal    totalPrice;
    private Integer       deliveryDays;
    private String        notes;
    private String        status;
    private LocalDateTime createdAt;
    private Long          requestId;
    private Long          partnerEntrepriseId;
    private String        partnerName;
    private String        partnerSector;
}
