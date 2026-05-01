package tn.esprit.backendmawalni.dto;

import lombok.Data;

@Data
public class CreditScoringResponseDTO {
    private Double probabilitySolvency;
    private Double bankingScore;
    private String category;
    private String decision;
    private String note;
}