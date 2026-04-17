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
public class PaymentProofResponseDTO {
    private Long paymentProofId;
    private String originalFileName;
    private String fileUrl;
    private String contentType;
    private Long fileSize;
    private LocalDateTime uploadedAt;

    private String ocrExtractedText;
    private Double detectedAmount;
    private String detectedRib;
    private String detectedReference;
    private LocalDateTime detectedPaymentDate;

    private Double verificationScore;
    private Boolean suspicious;
    private String status;
    private String adminComment;

    private Long blockedAccountId;
    private Long uploadedByUserId;
    private String uploadedByName;
    private String reviewedByName;
}