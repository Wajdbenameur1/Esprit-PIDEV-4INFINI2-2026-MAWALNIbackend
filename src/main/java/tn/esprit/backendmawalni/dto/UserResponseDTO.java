package tn.esprit.backendmawalni.dto;

import lombok.*;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.entities.enums.UserStatus;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponseDTO{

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

    // Optionnel : tu peux ajouter createdAt, updatedAt, status, etc. si besoin
}