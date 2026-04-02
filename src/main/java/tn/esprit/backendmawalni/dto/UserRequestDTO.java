package tn.esprit.backendmawalni.dto;

import lombok.*;
import tn.esprit.backendmawalni.entities.enums.HousingStatus;
import tn.esprit.backendmawalni.entities.enums.MaritalStatus;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.entities.enums.UserStatus;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRequestDTO {

    private String name;
    private String email;
    private String password;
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
}