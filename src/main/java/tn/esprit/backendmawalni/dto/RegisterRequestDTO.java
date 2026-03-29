// src/main/java/tn/esprit/backendmawalni/dto/RegisterRequestDTO.java
package tn.esprit.backendmawalni.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequestDTO {

    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caractères")
    private String name;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format email invalide")
    private String email;

    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 8, max = 64, message = "Le mot de passe doit contenir entre 8 et 64 caractères")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&_.\\-#^()+=])[A-Za-z\\d@$!%*?&_.\\-#^()+=]{8,}$",
            message = "Le mot de passe doit contenir au moins : "
                    + "1 majuscule, 1 minuscule, 1 chiffre et 1 caractère spécial (@$!%*?&_.#^()+=\\-)"
    )
    private String password;

    @NotBlank(message = "La confirmation est obligatoire")
    private String confirmPassword;

}