package tn.esprit.backendmawalni.config;  // adapte le package

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().permitAll()   // ← TOUT autorisé sans login (dev only !)
                )
                .csrf(csrf -> csrf.disable());  // ← désactive CSRF → POST passe

        return http.build();
    }
}