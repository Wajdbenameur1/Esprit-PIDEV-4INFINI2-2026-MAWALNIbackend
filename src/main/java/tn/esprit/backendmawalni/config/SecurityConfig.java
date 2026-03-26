package tn.esprit.backendmawalni.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;



@Configuration
@EnableWebSecurity
public class SecurityConfig implements WebMvcConfigurer {

    @Autowired
    private JwtAuthenticationFilter jwtAuthFilter;

    @Autowired
    private UserDetailsService userDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Activation de CORS
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // Désactivation de CSRF (pas nécessaire avec JWT)
                .csrf(csrf -> csrf.disable())

                // Règles d'autorisation
                .authorizeHttpRequests(auth -> auth
                        // Endpoints publics (authentification)
                        //.anyRequest().permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/credit-packs/**").permitAll()
                        .requestMatchers("/api/pack-fields/**").permitAll()  // <-- permis temporairement
                        .requestMatchers("/api/pack-documents/**").permitAll()
                        .requestMatchers("/api/projects/**").permitAll()
                        .requestMatchers("/api/documents/**").permitAll()
                        .requestMatchers("/api/expenses/**").permitAll()
                        .requestMatchers("/api/revenues/**").permitAll()
                        .requestMatchers("/api/risk/**").permitAll()

                        // Autres endpoints publics
                        .requestMatchers("/api/public/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/actuator/**").permitAll()

                        // Endpoints admin protégés
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(
                                "/api/auth/**",
                                "/api/auth/google",
                                "/api/auth/google-register",
                                "/uploads/**"              // ← AJOUTER : permet d'accéder aux fichiers uploadés
                        ).permitAll()
                        .requestMatchers("/client/payment/callback/**").permitAll()
                        .requestMatchers("/api/payment/paymee/webhook").permitAll()



                        // Tout le reste nécessite une authentification
                        .anyRequest().authenticated()
                )

                // Configuration de la gestion des sessions : STATELESS pour JWT
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // Ajout du provider d'authentification
                .authenticationProvider(authenticationProvider(passwordEncoder()))

                // Ajout du filtre JWT AVANT le filtre d'authentification standard
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Origines autorisées
        configuration.setAllowedOrigins(List.of(
                "http://localhost:4200",
                "http://127.0.0.1:4200",
                "http://localhost:8082",
                "https://unobjectivized-nonnaval-adam.ngrok-free.dev/client/payment/callback  "              // Ajoute ton domaine de production ici
        ));

        // Méthodes autorisées
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));

        // Tous les headers sont autorisés
        configuration.setAllowedHeaders(List.of("*"));

        // Headers exposés au frontend
        configuration.setExposedHeaders(List.of("Authorization", "Content-Disposition"));

        // Important pour les credentials
        configuration.setAllowCredentials(true);

        // Cache du preflight request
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
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }


    @Bean
    public AuthenticationProvider authenticationProvider(PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();

        authProvider.setUserDetailsService(userDetailsService); // ✅ ici
        authProvider.setPasswordEncoder(passwordEncoder);       // ✅ ici

        return authProvider;
    }
    @Bean
    public OncePerRequestFilter coopHeaderFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain filterChain)
                    throws ServletException, IOException {

                // Autoriser le postMessage entre fenêtres (requis par le popup Google)
                response.setHeader("Cross-Origin-Opener-Policy", "same-origin-allow-popups");

                // Autoriser les ressources cross-origin (SDK Google)
                response.setHeader("Cross-Origin-Resource-Policy", "cross-origin");

                filterChain.doFilter(request, response);
            }
        };
    }
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Servir les fichiers uploadés depuis le dossier uploads/ à la racine du projet
        // URL : http://localhost:8082/uploads/avatars/avatar_xxx.jpg
        registry
                .addResourceHandler("/uploads/**")
                .addResourceLocations("file:uploads/")
                .setCachePeriod(3600);
    }



}
