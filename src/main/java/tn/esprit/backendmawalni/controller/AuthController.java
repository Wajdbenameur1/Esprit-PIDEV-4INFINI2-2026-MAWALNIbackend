// src/main/java/tn/esprit/backendmawalni/controller/AuthController.java
package tn.esprit.backendmawalni.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.LoginRequestDTO;
import tn.esprit.backendmawalni.dto.RegisterRequestDTO;
import tn.esprit.backendmawalni.dto.UserResponseDTO;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.entities.enums.UserStatus;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.AuthService;
import tn.esprit.backendmawalni.service.JwtService;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    // ════════════════════════════════════════════════════════════
    // INSCRIPTION → email d'activation envoyé automatiquement
    // ════════════════════════════════════════════════════════════
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequestDTO dto) {
        try {
            UserResponseDTO created = authService.register(dto);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "message", "Compte créé ! Veuillez vérifier votre email pour activer votre compte.",
                    "email", created.getEmail()
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ════════════════════════════════════════════════════════════
    // ACTIVATION via le token reçu par email
    // ════════════════════════════════════════════════════════════
    @GetMapping("/activate")
    public ResponseEntity<?> activateAccount(@RequestParam String token) {
        try {
            authService.activateAccount(token);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Compte activé avec succès ! Vous pouvez maintenant vous connecter."
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", ex.getMessage()
            ));
        }
    }

    // ════════════════════════════════════════════════════════════
    // RENVOI du lien d'activation
    // ════════════════════════════════════════════════════════════
    @PostMapping("/resend-activation")
    public ResponseEntity<?> resendActivation(@RequestBody Map<String, String> body) {
        try {
            String email = body.get("email");
            if (email == null || email.isBlank())
                return ResponseEntity.badRequest().body(Map.of("message", "Email requis"));

            authService.resendActivationEmail(email);
            return ResponseEntity.ok(Map.of(
                    "message", "Un nouveau lien d'activation a été envoyé à " + email
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ════════════════════════════════════════════════════════════
    // CONNEXION — bloquée si email non vérifié
    // ════════════════════════════════════════════════════════════
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequestDTO dto) {
        try {
            User user = userRepository.findByEmail(dto.getEmail())
                    .orElseThrow(() -> new BadCredentialsException("Email ou mot de passe incorrect"));

            // ── Compte bloqué → refus immédiat (tous les rôles) ──────────────
            if (user.getStatus() == UserStatus.BLOCKED) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                        "success", false,
                        "message", "Your account has been suspended. Please contact the administrator.",
                        "accountBlocked", true
                ));
            }

            // ── Activation email (Clients uniquement) ────────────────────────
            if (user.getRole() == Role.Clients && !user.isEmailVerified()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                        "success", false,
                        "message", "Votre compte n'est pas encore activé. Vérifiez votre email.",
                        "emailNotVerified", true,
                        "email", user.getEmail()
                ));
            }

            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getPassword())
            );

            String jwtToken = jwtService.generateToken(user);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("token", jwtToken);
            response.put("userId", user.getUserId());
            response.put("email", user.getEmail());
            response.put("name", user.getName());
            response.put("role", user.getRole().name());

            return ResponseEntity.ok(response);

        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Email ou mot de passe incorrect"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Erreur lors de la connexion : " + e.getMessage()));
        }
    }

    // ════════════════════════════════════════════════════════════
    // ME
    // ════════════════════════════════════════════════════════════
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal()))
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        User user = userRepository.findByEmail(auth.getName()).orElse(null);
        if (user == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).build();

        return ResponseEntity.ok(Map.of(
                "userId", user.getUserId(),
                "email", user.getEmail(),
                "name", user.getName(),
                "role", user.getRole().name()
        ));
    }

    // ════════════════════════════════════════════════════════════
    // REFRESH TOKEN
    // ════════════════════════════════════════════════════════════
    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@RequestHeader("Authorization") String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer "))
                return ResponseEntity.badRequest().body(Map.of("message", "Token manquant"));

            String token = authHeader.substring(7);
            String email = jwtService.extractUsername(token);
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

            return ResponseEntity.ok(Map.of("success", true, "token", jwtService.generateToken(user)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Token invalide ou expiré"));
        }
    }

    // ════════════════════════════════════════════════════════════
    // LOGOUT
    // ════════════════════════════════════════════════════════════
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletResponse response) {
        return ResponseEntity.ok(Map.of(
                "message", "Déconnexion réussie côté client. Supprimez le token."
        ));
    }

    // ════════════════════════════════════════════════════════════
    // FORGOT PASSWORD — envoie le lien de réinitialisation
    // ════════════════════════════════════════════════════════════
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        if (email == null || email.isBlank())
            return ResponseEntity.badRequest().body(Map.of("message", "Email requis"));

        try {
            authService.forgotPassword(email);
        } catch (IllegalArgumentException ex) {
            // Volontairement silencieux : ne pas révéler si l'email existe ou non
        }

        // Toujours retourner le même message (sécurité anti-énumération)
        return ResponseEntity.ok(Map.of(
                "message", "Si un compte existe avec cet email, un lien de réinitialisation a été envoyé."
        ));
    }

    // ════════════════════════════════════════════════════════════
    // RESET PASSWORD — définir le nouveau mot de passe
    // ════════════════════════════════════════════════════════════
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> body) {
        try {
            String token           = body.get("token");
            String newPassword     = body.get("newPassword");
            String confirmPassword = body.get("confirmPassword");

            if (token == null || newPassword == null || confirmPassword == null)
                return ResponseEntity.badRequest().body(Map.of("message", "Paramètres manquants"));

            authService.resetPassword(token, newPassword, confirmPassword);
            return ResponseEntity.ok(Map.of(
                    "message", "Mot de passe réinitialisé avec succès. Vous pouvez maintenant vous connecter."
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }
}