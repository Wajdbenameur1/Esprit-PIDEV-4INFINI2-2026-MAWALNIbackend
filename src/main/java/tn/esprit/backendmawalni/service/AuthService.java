// src/main/java/tn/esprit/backendmawalni/service/AuthService.java
package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.enums.UserStatus;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.dto.RegisterRequestDTO;
import tn.esprit.backendmawalni.dto.UserResponseDTO;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.Role;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;   // ← doit être défini dans SecurityConfig
    private final UserService userService;           // pour réutiliser le mapping

    public UserResponseDTO register(RegisterRequestDTO dto) {

        // 1. Vérification mots de passe identiques
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new IllegalArgumentException("Les mots de passe ne correspondent pas");
        }

        // 2. Email déjà utilisé ?
        if (userRepository.existsByEmail(dto.getEmail().trim().toLowerCase())) {
            throw new IllegalArgumentException("Cet email est déjà utilisé");
        }

        // 3. Création utilisateur
        User user = new User();
        user.setName(dto.getName().trim());
        user.setEmail(dto.getEmail().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));  // ← HASHAGE OBLIGATOIRE
        user.setRole(Role.Clients);
        user.setStatus(UserStatus.ACTIVE);
        // ← FORCÉ ICI – jamais depuis le front

        User savedUser = userRepository.save(user);

        return userService.mapToResponseDto(savedUser);
    }
}