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

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserService userService;
    private final EmailService emailService;

    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&_.\\-#^()+=])[A-Za-z\\d@$!%*?&_.\\-#^()+=]{8,64}$"
    );

    // ─── Inscription ──────────────────────────────────────────────────────────
    public UserResponseDTO register(RegisterRequestDTO dto) {

        if (!dto.getPassword().equals(dto.getConfirmPassword()))
            throw new IllegalArgumentException("Les mots de passe ne correspondent pas");

        if (!PASSWORD_PATTERN.matcher(dto.getPassword()).matches())
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins 8 caractères, " +
                            "une majuscule, une minuscule, un chiffre et un caractère spécial");

        if (userRepository.existsByEmail(dto.getEmail().trim().toLowerCase()))
            throw new IllegalArgumentException("Cet email est déjà utilisé");

        String token = UUID.randomUUID().toString();

        User user = new User();
        user.setName(dto.getName().trim());
        user.setEmail(dto.getEmail().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(Role.Clients);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(false);
        user.setVerificationToken(token);
        user.setVerificationTokenExpiry(LocalDateTime.now().plusHours(24));

        User savedUser = userRepository.save(user);
        emailService.sendActivationEmail(savedUser.getEmail(), savedUser.getName(), token);

        return userService.mapToResponseDto(savedUser);
    }

    // ─── Activation du compte (Clients uniquement) ────────────────────────────
    public void activateAccount(String token) {

        User user = userRepository.findByVerificationToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Lien d'activation invalide"));

        if (user.getRole() != Role.Clients)
            throw new IllegalArgumentException("Ce processus d'activation ne concerne pas ce type de compte");

        if (LocalDateTime.now().isAfter(user.getVerificationTokenExpiry()))
            throw new IllegalArgumentException("Le lien d'activation a expiré. Veuillez en demander un nouveau.");

        if (user.isEmailVerified())
            throw new IllegalArgumentException("Ce compte est déjà activé");

        user.setEmailVerified(true);
        user.setVerificationToken(null);
        user.setVerificationTokenExpiry(null);
        userRepository.save(user);
    }

    // ─── Renvoi activation (Clients uniquement) ───────────────────────────────
    public void resendActivationEmail(String email) {

        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Aucun compte trouvé avec cet email"));

        if (user.getRole() != Role.Clients)
            throw new IllegalArgumentException("Ce processus d'activation ne concerne pas ce type de compte");

        if (user.isEmailVerified())
            throw new IllegalArgumentException("Ce compte est déjà activé");

        String newToken = UUID.randomUUID().toString();
        user.setVerificationToken(newToken);
        user.setVerificationTokenExpiry(LocalDateTime.now().plusHours(24));
        userRepository.save(user);
        emailService.sendActivationEmail(user.getEmail(), user.getName(), newToken);
    }

    // ─── Demande de réinitialisation du mot de passe ──────────────────────────
    public void forgotPassword(String email) {

        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Aucun compte trouvé avec cet email"));

        // Générer un token valable 1 heure
        String token = UUID.randomUUID().toString();
        user.setResetPasswordToken(token);
        user.setResetPasswordTokenExpiry(LocalDateTime.now().plusHours(1));
        userRepository.save(user);

        emailService.sendPasswordResetEmail(user.getEmail(), user.getName(), token);
    }

    // ─── Réinitialisation effective du mot de passe ───────────────────────────
    public void resetPassword(String token, String newPassword, String confirmPassword) {

        // 1. Vérifier que les mots de passe correspondent
        if (!newPassword.equals(confirmPassword))
            throw new IllegalArgumentException("Les mots de passe ne correspondent pas");

        // 2. Validation stricte du nouveau mot de passe
        if (!PASSWORD_PATTERN.matcher(newPassword).matches())
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins 8 caractères, " +
                            "une majuscule, une minuscule, un chiffre et un caractère spécial");

        // 3. Trouver l'utilisateur via le token
        User user = userRepository.findByResetPasswordToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Lien de réinitialisation invalide"));

        // 4. Vérifier l'expiration
        if (LocalDateTime.now().isAfter(user.getResetPasswordTokenExpiry()))
            throw new IllegalArgumentException("Le lien a expiré. Veuillez faire une nouvelle demande.");

        // 5. Mettre à jour le mot de passe + invalider le token
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetPasswordToken(null);
        user.setResetPasswordTokenExpiry(null);
        userRepository.save(user);
    }
}