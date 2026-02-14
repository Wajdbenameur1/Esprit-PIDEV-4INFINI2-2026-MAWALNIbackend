/*package tn.esprit.backendmawalni.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {  // ou WebSecurityConfig, SecurityConfiguration...

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))  // ← très important !
                .csrf(csrf -> csrf.disable())  // désactive si API pure (sinon configure correctement)

                // Tes règles d'autorisation
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/public/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                );

        // Optionnel : si tu utilises JWT ou autre
        // .oauth2ResourceServer(...) ou .httpBasic() ou .formLogin() etc.

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // ← Mets tes origines ici (change en prod !)
        configuration.setAllowedOrigins(List.of(
                "http://localhost:4200",       // Angular dev
                "http://127.0.0.1:4200",
                "https://ton-frontend.com"     // ← ajoute ton domaine prod
        ));

        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));           // ou liste précise : "Authorization", "Content-Type"...
        configuration.setExposedHeaders(List.of("Authorization", "Content-Disposition")); // si besoin
        configuration.setAllowCredentials(true);                 // très important si cookies ou auth avec credentials
        configuration.setMaxAge(3600L);                          // 1 heure de cache pour preflight

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);  // applique à tous les endpoints

        return source;
    }
}*/