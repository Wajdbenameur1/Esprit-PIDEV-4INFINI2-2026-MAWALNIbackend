package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OcrAnalysisResult {
    private String extractedText;
    private Double detectedAmount;
    private String detectedRib;
    private String detectedReference;
    private LocalDateTime detectedPaymentDate;
    private Double score;
    private Boolean suspicious;
}