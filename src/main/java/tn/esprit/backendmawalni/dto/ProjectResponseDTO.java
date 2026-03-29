package tn.esprit.backendmawalni.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ProjectResponseDTO {

    private Long projectId;
    private String projectName;
    private String status;
    private Double calculatedMaxAmount;
    private LocalDateTime requestDate;
    private LocalDateTime decisionDate;
    private Boolean clientConfirmation;
    private String adminComment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String dynamicFields;

    private CreditPackDTO creditPack;

    @Data
    public static class CreditPackDTO {
        private Long packId;
        private String name;
        private String sector;          // ✅ AJOUT — champ manquant
        private Double maxRatioOnSalary;
    }
}