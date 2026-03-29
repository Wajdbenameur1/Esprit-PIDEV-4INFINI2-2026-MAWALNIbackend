package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PackFormResponseDTO {

    // ── Champs fixes du pack ──
    private Long packId;
    private String name;
    private String sector;
    private String description;
    private Double maxRatioOnSalary;

    // ── Champs dynamiques et documents ──
    private List<FieldDTO> fields;
    private List<String> documents;

    // ── Classe interne pour les champs dynamiques ──
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldDTO {
        private String fieldKey;
        private String label;
        private String fieldType;
        private Boolean required;
    }
}