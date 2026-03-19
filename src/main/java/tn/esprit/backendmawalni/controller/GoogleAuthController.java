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
    private final PasswordEncoder passwordEncoder;

    @Value("${google.client-id}")
    private String googleClientId;

    // ════════════════════════════════════════════════════════════
    // POST /api/auth/google  — Login (page de connexion)
    // Compte existant → connexion | Nouveau → création
    // ════════════════════════════════════════════════════════════
    @PostMapping("/google")
    public ResponseEntity<?> googleLogin(@RequestBody Map<String, String> body) {
        log.info("Google login request");
        try {
            return resolveGoogleUser(body, false);
        } catch (Exception e) {
            log.error("Google login error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Server error: " + e.getMessage()));
        }
    }

    // ════════════════════════════════════════════════════════════
    // POST /api/auth/google-register  — Register (page d'inscription)
    // Compte existant → 409 Conflict | Nouveau → création
    // ════════════════════════════════════════════════════════════
    @PostMapping("/google-register")
    public ResponseEntity<?> googleRegister(@RequestBody Map<String, String> body) {
        log.info("Google register request");
        try {
            return resolveGoogleUser(body, true);
        } catch (Exception e) {
            log.error("Google register error", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Server error: " + e.getMessage()));
        }
    }

    // ── Logique partagée ──────────────────────────────────────────────────────
    private ResponseEntity<?> resolveGoogleUser(Map<String, String> body,
                                                boolean registerOnly) throws Exception {
        String idToken = body.get("idToken");
        String email   = body.get("email");
        String name    = body.get("name");

        // Extraire email depuis idToken si fourni
        if (idToken != null && !idToken.isBlank()) {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(Collections.singletonList(googleClientId))
                    .build();
            GoogleIdToken googleIdToken = verifier.verify(idToken);
            if (googleIdToken == null)
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid or expired Google token"));

            GoogleIdToken.Payload payload = googleIdToken.getPayload();
            email = payload.getEmail();
            name  = (String) payload.get("name");
        }

        if (email == null || email.isBlank())
            return ResponseEntity.badRequest().body(Map.of("message", "Email is required"));

        String normalizedEmail = email.toLowerCase().trim();
        Optional<User> existing = userRepository.findByEmail(normalizedEmail);

        if (existing.isPresent()) {
            User user = existing.get();

            // ── Page inscription : compte existant → bloquer ─────────────────
            if (registerOnly) {
                log.warn("Google register refused — account already exists: {}", normalizedEmail);
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                        "success",       false,
                        "accountExists", true,
                        "message", "An account already exists with this Google email. Please sign in instead."
                ));
            }

            // ── Page connexion : seuls les Clients peuvent utiliser Google ────
            if (user.getRole() != Role.Clients) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                        "message", "Google sign-in is only available for clients. Please use your credentials."
                ));
            }

            if (user.getStatus() == UserStatus.BLOCKED) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                        "message", "Your account has been suspended. Please contact the administrator.",
                        "accountBlocked", true
                ));
            }

            return buildJwtResponse(user);
        }

        // ── Nouveau compte → toujours Clients, emailVerified = true ──────────
        log.info("Creating new Client account via Google: {}", normalizedEmail);
        User user = new User();
        user.setEmail(normalizedEmail);
        user.setName(name != null && !name.isBlank() ? name : normalizedEmail);
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setRole(Role.Clients);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);        // Google garantit l'email
        user.setVerificationToken(null);
        user.setVerificationTokenExpiry(null);
        user = userRepository.save(user);

        return buildJwtResponse(user);
    }

    private ResponseEntity<?> buildJwtResponse(User user) {
        String jwt = jwtService.generateToken(user);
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