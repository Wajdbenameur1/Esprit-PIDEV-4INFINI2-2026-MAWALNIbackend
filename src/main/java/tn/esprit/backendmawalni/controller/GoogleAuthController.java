package tn.esprit.backendmawalni.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.nio.charset.StandardCharsets;
import java.util.Base64;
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
    private final ObjectMapper objectMapper;

    @Value("${google.client-id}")
    private String googleClientId;

    // ── Decode Google ID token payload (Base64 JWT, no network call needed) ──
    @SuppressWarnings("unchecked")
    private Map<String, Object> decodeGoogleToken(String idToken) {
        try {
            String[] parts = idToken.split("\\.");
            if (parts.length < 2) return null;
            // Pad base64url to multiple of 4
            String part = parts[1];
            int pad = part.length() % 4;
            if (pad != 0) part = part + "=".repeat(4 - pad);
            byte[] bytes = Base64.getUrlDecoder().decode(part);
            String json = new String(bytes, StandardCharsets.UTF_8);
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            log.error("Failed to decode Google token: {}", e.getMessage());
            return null;
        }
    }

    // POST /api/auth/google — Login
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

    // POST /api/auth/google-register — Register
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

    private ResponseEntity<?> resolveGoogleUser(Map<String, String> body,
                                                boolean registerOnly) {
        String idToken = body.get("idToken");
        String email   = body.get("email");
        String name    = body.get("name");

        // Extract email/name from idToken JWT payload (no network call)
        if (idToken != null && !idToken.isBlank()) {
            Map<String, Object> payload = decodeGoogleToken(idToken);
            if (payload == null) {
                log.error("Google token decode failed");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid Google token"));
            }
            // Verify audience
            Object aud = payload.get("aud");
            if (aud != null && !googleClientId.equals(aud.toString())) {
                log.error("Token audience mismatch. Expected: {}, Got: {}", googleClientId, aud);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Token audience mismatch"));
            }
            email = (String) payload.get("email");
            name  = (String) payload.get("name");
            log.info("Google token decoded OK — email: {}", email);
        }

        if (email == null || email.isBlank())
            return ResponseEntity.badRequest().body(Map.of("message", "Email is required"));

        String normalizedEmail = email.toLowerCase().trim();
        Optional<User> existing = userRepository.findByEmail(normalizedEmail);

        if (existing.isPresent()) {
            User user = existing.get();

            if (registerOnly) {
                log.warn("Google register refused — account already exists: {}", normalizedEmail);
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                        "success",       false,
                        "accountExists", true,
                        "message", "An account already exists with this Google email. Please sign in instead."
                ));
            }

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

        // New account
        log.info("Creating new Client account via Google: {}", normalizedEmail);
        User user = new User();
        user.setEmail(normalizedEmail);
        user.setName(name != null && !name.isBlank() ? name : normalizedEmail);
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setRole(Role.Clients);
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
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
