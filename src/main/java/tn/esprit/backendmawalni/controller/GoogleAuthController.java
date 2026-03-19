// src/main/java/tn/esprit/backendmawalni/controller/GoogleAuthController.java
package tn.esprit.backendmawalni.controller;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.entities.enums.UserStatus;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.JwtService;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
public class GoogleAuthController {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;   // ← pour encoder un mot de passe aléatoire

    @Value("${google.client-id}")
    private String googleClientId;

    @PostMapping("/google")
    public ResponseEntity<?> googleLogin(@RequestBody Map<String, String> body) {

        log.info("Google login - champs reçus : {}", body.keySet());

        String idToken = body.get("idToken");
        String email   = body.get("email");
        String name    = body.get("name");

        try {
            // CAS 1 : idToken JWT fourni (One Tap)
            if (idToken != null && !idToken.isBlank()) {
                return handleIdToken(idToken);
            }
            // CAS 2 : fallback email direct (access_token flow)
            if (email != null && !email.isBlank()) {
                return buildResponse(email, name);
            }

            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Données Google manquantes"));

        } catch (Exception e) {
            log.error("Erreur Google login : {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Erreur serveur : " + e.getMessage()));
        }
    }

    // ── Vérification idToken JWT ──────────────────────────────────────────────
    private ResponseEntity<?> handleIdToken(String idToken) throws Exception {
        GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(googleClientId))
                .build();

        GoogleIdToken googleIdToken = verifier.verify(idToken);
        if (googleIdToken == null) {
            log.warn("Token Google invalide ou expiré");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Token Google invalide ou expiré"));
        }

        GoogleIdToken.Payload payload = googleIdToken.getPayload();
        return buildResponse(payload.getEmail(), (String) payload.get("name"));
    }

    // ── Chercher / créer l'utilisateur ────────────────────────────────────────
    private ResponseEntity<?> buildResponse(String email, String name) {

        String normalizedEmail = email.toLowerCase().trim();
        Optional<User> existing = userRepository.findByEmail(normalizedEmail);
        User user;

        if (existing.isPresent()) {
            user = existing.get();

            // Seuls les Clients peuvent utiliser Google
            if (user.getRole() != Role.Clients) {
                log.warn("Connexion Google refusée pour le rôle : {}", user.getRole());
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                        "message", "La connexion Google est réservée aux clients. " +
                                "Utilisez vos identifiants habituels."
                ));
            }

        } else {
            log.info("Création compte Client via Google : {}", normalizedEmail);
            user = new User();
            user.setEmail(normalizedEmail);
            user.setName(name != null && !name.isBlank() ? name : normalizedEmail);

            // ← Mot de passe aléatoire encodé (évite la contrainte NOT NULL)
            user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));

            user.setRole(Role.Clients);
            user.setStatus(UserStatus.ACTIVE);
            user.setEmailVerified(true);    // Google garantit l'email
            user.setVerificationToken(null);
            user.setVerificationTokenExpiry(null);
            user = userRepository.save(user);
        }

        if (user.getStatus() == UserStatus.BLOCKED) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "Votre compte est bloqué. Contactez l'administrateur."));
        }

        String jwt = jwtService.generateToken(user);
        log.info("JWT généré avec succès pour : {}", normalizedEmail);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("token",   jwt);
        response.put("userId",  user.getUserId());
        response.put("email",   user.getEmail());
        response.put("name",    user.getName());
        response.put("role",    user.getRole().name());

        return ResponseEntity.ok(response);
    }
}