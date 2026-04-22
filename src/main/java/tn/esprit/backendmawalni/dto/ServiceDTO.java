package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceDTO {

    private Long          serviceId;
    private String        nameService;
    private String        description;
    private BigDecimal    price;
    private LocalDateTime createdAt;

    private Long          partnerEntrepriseId;
    private String        partnerName;
    private String        partnerSector;
    private String        companyName;

    // Boolean (pas boolean) — Lombok @Builder génère .hasImage(value) correctement
    private Boolean       hasImage;
    private Integer       stockInitial;
    private String        category;
}