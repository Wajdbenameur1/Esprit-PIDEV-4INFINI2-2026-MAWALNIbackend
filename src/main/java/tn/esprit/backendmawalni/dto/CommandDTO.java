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

    // Montant envoyé par le frontend (déjà après promos côté client)
    private String        amount;

    private String        status;
    private LocalDateTime createdAt;

    // Relations — IDs directs (DTO pattern)
    private Long          userId;
    private Long          serviceId;

    // Infos supplémentaires en lecture
    private String        userName;
    private String        serviceName;

    // ── Champs promo (réponse uniquement, pas persistés) ────────────────────
    // Le frontend calcule les promos ; le backend les confirme et les renvoie
    private boolean       discountApplied;
    private String        originalAmount;
    private Integer       discountPercentage;
}