package tn.esprit.backendmawalni.controller;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.LoginRequestDTO;
import tn.esprit.backendmawalni.dto.RegisterRequestDTO;
import tn.esprit.backendmawalni.dto.UserResponseDTO;
import tn.esprit.backendmawalni.entities.User;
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
    // INSCRIPTION
    // ════════════════════════════════════════════════════════════
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequestDTO dto) {
        try {
            UserResponseDTO created = authService.register(dto);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    // ════════════════════════════════════════════════════════════
    // CONNEXION (login) - AVEC JWT
    // ════════════════════════════════════════════════════════════
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequestDTO dto) {
        try {
            // 1. Tentative d'authentification via Spring Security
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            dto.getEmail(),
                            dto.getPassword()
                    )
            );

            // 2. Récupération de l'utilisateur
            User user = userRepository.findByEmail(dto.getEmail())
                    .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

            // 3. Génération du token JWT
            String jwtToken = jwtService.generateToken(user);

            // 4. Construction de la réponse pour le frontend
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("token", jwtToken);                    // ← TOKEN JWT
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
    // Endpoint pour récupérer l'utilisateur connecté (via JWT)
    // ════════════════════════════════════════════════════════════
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String email = auth.getName();
        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.getUserId());
        response.put("email", user.getEmail());
        response.put("name", user.getName());
        response.put("role", user.getRole().name());

        return ResponseEntity.ok(response);
    }

    // ════════════════════════════════════════════════════════════
    // Optionnel : Endpoint pour rafraîchir le token
    // ════════════════════════════════════════════════════════════
    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@RequestHeader("Authorization") String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("message", "Token manquant"));
            }

            String token = authHeader.substring(7);
            String email = jwtService.extractUsername(token);
            
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

            // Génération d'un nouveau token
            String newToken = jwtService.generateToken(user);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "token", newToken
            ));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Token invalide ou expiré"));
        }
    }
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletResponse response) {
        // Option A : ne rien faire côté serveur (le plus courant)
        return ResponseEntity.ok(Map.of(
                "message", "Déconnexion réussie côté client. Supprimez le token."
        ));

        // Option B : si tu veux quand même renvoyer un header pour forcer le navigateur
        // response.setHeader("Clear-Site-Data", "\"cookies\", \"storage\"");
        // return ResponseEntity.noContent().build();
    }

}
