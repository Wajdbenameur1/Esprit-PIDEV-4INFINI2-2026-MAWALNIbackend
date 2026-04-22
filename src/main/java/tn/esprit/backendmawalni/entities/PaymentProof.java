package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.PaymentProofStatus;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentProof {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentProofId;

    private String originalFileName;
    private String storedFileName;
    private String filePath;
    private String fileUrl;
    private String contentType;
    private Long fileSize;

    private LocalDateTime uploadedAt;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String ocrExtractedText;

    private Double detectedAmount;
    private String detectedRib;
    private String detectedReference;
    private LocalDateTime detectedPaymentDate;

    private Double verificationScore;
    private Boolean suspicious;

    // ✅ Champs de vérification persistés
    private Boolean amountMatches;
    private Boolean ribMatches;
    private Boolean referenceFound;
    private Boolean paymentDateFound;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String mismatchReasonsJson; // stocké en JSON string

    @Enumerated(EnumType.STRING)
    private PaymentProofStatus status;

    @Column(length = 1000)
    private String adminComment;

    @ManyToOne
    @JoinColumn(name = "blocked_account_id")
    private BlockedAccount blockedAccount;

    @ManyToOne
    @JoinColumn(name = "uploaded_by_user_id")
    private User uploadedBy;

    @ManyToOne
    @JoinColumn(name = "reviewed_by_admin_id")
    private User reviewedBy;

    private LocalDateTime reviewedAt;
}