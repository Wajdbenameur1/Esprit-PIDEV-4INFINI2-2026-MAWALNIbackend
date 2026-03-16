package tn.esprit.backendmawalni.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Activation de CORS (doit être avant les règles d'autorisation)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // Désactivation de CSRF (standard pour une API REST en développement)
                .csrf(csrf -> csrf.disable())

                // Règles d'autorisation - L'ORDRE EST TRÈS IMPORTANT
                .authorizeHttpRequests(auth -> auth
                                // ────────────────────────────────────────────────────────────────
                                // TOUS les endpoints d'authentification sont publics
                                .requestMatchers("/api/auth/**").permitAll()



                                // Autres endpoints publics si besoin
                                .requestMatchers("/api/public/**").permitAll()
                                .requestMatchers("/api/credit-packs/**").permitAll()
                                .requestMatchers("/api/pack-fields/**").permitAll()  // <-- permis temporairement
                                .requestMatchers("/api/pack-documents/**").permitAll()
                                .requestMatchers("/api/projects/**").permitAll()
                                .requestMatchers("/api/documents/**").permitAll()
                                .requestMatchers("/api/expenses/**").permitAll()
                                .requestMatchers("/api/revenues/**").permitAll()
                                .requestMatchers("/api/risk/**").permitAll()

                                // <-- permis temporairement
                                .requestMatchers("/api/risk/calculate/**").permitAll()
                                .requestMatchers("/error").permitAll()           // utile pour les erreurs
                                .requestMatchers("/actuator/**").permitAll()     // si tu utilises actuator

                                // Endpoints admin protégés (exemple)
                                .requestMatchers("/api/admin/**").hasRole("ADMIN")

                                // Tout le reste nécessite une authentification
                                .anyRequest().authenticated()
                        // ────────────────────────────────────────────────────────────────
                );

        // Si tu veux activer l'authentification basique temporairement (pour tester)
        // .httpBasic(withDefaults());

        // Si tu utilises JWT plus tard, tu ajouteras ici :
        // .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Origines autorisées en développement
        configuration.setAllowedOrigins(List.of(
                "http://localhost:4200",
                "http://127.0.0.1:4200"
                // Ajoute ton domaine de production plus tard :
                // "https://ton-app-frontend.com"
        ));

        // Méthodes autorisées
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));

        // Tous les headers sont autorisés (pratique en dev)
        configuration.setAllowedHeaders(List.of("*"));

        // Headers que le frontend peut lire
        configuration.setExposedHeaders(List.of("Authorization", "Content-Disposition"));

        // Important si tu utilises credentials (cookies, Authorization header, etc.)
        configuration.setAllowCredentials(true);

        // Cache du preflight request (OPTIONS) pendant 1 heure
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}