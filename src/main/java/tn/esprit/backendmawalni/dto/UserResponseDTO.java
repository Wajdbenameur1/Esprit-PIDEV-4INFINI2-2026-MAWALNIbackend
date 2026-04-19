package tn.esprit.backendmawalni.dto;

import lombok.*;
import tn.esprit.backendmawalni.entities.enums.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponseDTO {

    private Long userId;
    private String name;
    private String email;
    private String address;
    private String numTelephone;
    private String photoUrl;
    private String idCardPhotoUrl;
    private String payslipPhotoUrl;
    private Role role;
    private Double salary;
    private UserStatus status;

    // ── Situation personnelle ──────────────────────────────────────────────────
    private MaritalStatus maritalStatus;
    private Integer numberOfChildren;
    private HousingStatus housingStatus;

    // ── Nouveaux champs KYC ────────────────────────────────────────────────────
    private String signatureUrl;
    private String idCardFrontUrl;
    private String idCardBackUrl;
    private String bankIdentifier;

    // ── Résultats de vérification IA ──────────────────────────────────────────
    private VerificationStatus idVerificationStatus;
    private String idVerificationDetails;
    private VerificationStatus bankVerificationStatus;
    private String bankVerificationDetails;
}