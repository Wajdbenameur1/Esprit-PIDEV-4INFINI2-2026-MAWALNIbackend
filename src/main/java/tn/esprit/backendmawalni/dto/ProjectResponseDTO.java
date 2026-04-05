package tn.esprit.backendmawalni.dto;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * DTO de réponse pour un Project.
 *
 * ── Nouveautés ─────────────────────────────────────────────────────────────
 *  guarantorAmount : montant garant déclaré par le client.
 *  maxAmount       : montant maximum accordable calculé (stocké en BDD).
 * ───────────────────────────────────────────────────────────────────────────
 */
@Data
public class ProjectResponseDTO {

    private Long          projectId;
    private String        projectName;
    private String        status;
    private String        dynamicFields;
    private String        adminComment;
    private LocalDateTime requestDate;
    private LocalDateTime decisionDate;
    private Boolean       clientConfirmation;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** ★ NOUVEAU — Montant garant déclaré par le client (en DT). */
    private Double guarantorAmount;

    /**
     * ★ NOUVEAU — Montant maximum accordable (en DT).
     * Calculé : guarantorAmount × pack.maxRatioOnSalary
     * C'est cette valeur que le module remboursement doit utiliser.
     */
    private Double maxAmount;

    /**
     * @deprecated Ancienne valeur (salaire user × ratio × 5).
     * Gardé pour compatibilité avec les anciennes demandes.
     */
    @Deprecated
    private Double calculatedMaxAmount;

    /** Informations résumées du pack associé. */
    private CreditPackDTO creditPack;

    @Data
    public static class CreditPackDTO {
        private Long   packId;
        private String name;
        private String sector;
        private Double maxRatioOnSalary;

        /** ★ NOUVEAU — Montant minimum garant du pack. */
        private Double minGuarantorAmount;
    }
}