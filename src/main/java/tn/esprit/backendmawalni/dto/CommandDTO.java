package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommandDTO {

    private Long          commandId;
    private String        amount;
    private String        status;
    private LocalDateTime createdAt;

    // IDs pour les relations
    private Long   userId;
    private Long   serviceId;
    private String userName;
    private String serviceName;

    // ─── Champs promo 20% (calculés à la création) ───────────────────────────
    private boolean discountApplied;
    private String  originalAmount;
    private Integer discountPercentage;
}