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
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth

                        // ── CORS preflight ────────────────────────────────
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // ── Auth publique ─────────────────────────────────
                        .requestMatchers("/api/auth/**").permitAll()

                        // ── Swagger / OpenAPI UI ──────────────────────────
                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/swagger-resources/**",
                                "/webjars/**"
                        ).permitAll()

                        // ── APIs publiques ────────────────────────────────
                        .requestMatchers("/api/expenses/**").permitAll()
                        .requestMatchers("/api/revenues/**").permitAll()
                        .requestMatchers("/api/risk/**").permitAll()
                        .requestMatchers("/api/blogs/**").permitAll()
                        .requestMatchers("/api/comments/**").permitAll()
                        .requestMatchers("/api/financial-insights/**").permitAll()
                        .requestMatchers("/api/public/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/services").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/services/*/image").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/services/search").permitAll()
                        .requestMatchers("/api/auth/google", "/api/auth/google-register", "/uploads/**").permitAll()
                        .requestMatchers("/client/payment/callback/**").permitAll()
                        .requestMatchers("/api/payment/paymee/webhook").permitAll()
                        .requestMatchers("/ws/**").permitAll()
                        .requestMatchers("/api/chat/upload").authenticated()
                        .requestMatchers("/api/chat/send-media").authenticated()
                        .requestMatchers("/api/partner/stats").authenticated()
                        .requestMatchers("/api/chat/**").authenticated()

                        .requestMatchers("/api/credit-scoring/**").permitAll()

                        // ── Face ID — photo de référence publique ─────────
                        // face-api.js charge l'image sans JWT via faceapi.fetchImage()
                        .requestMatchers("/api/users/photo-proxy").permitAll()
                        .requestMatchers("/api/card-verification/proxy-photo").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/card-accounts/*/photo").permitAll()

                        // ── Admin uniquement ──────────────────────────────
                        .requestMatchers("/api/admin/**").hasAuthority("ROLE_Admin")

                        // ── Endpoints protégés (JWT requis) ───────────────
                        .requestMatchers("/api/notifications/**").authenticated()
                        .requestMatchers("/api/financial/**").authenticated()
                        .requestMatchers("/api/users/**").authenticated()
                        .requestMatchers("/api/card-accounts/**").authenticated()
                        .requestMatchers("/api/supplier-cards/**").authenticated()
                        .requestMatchers("/api/bo2/**").authenticated()
                        .requestMatchers("/api/fraud/**", "/ws-fraud/**").permitAll()
                        .requestMatchers("/api/transactions/**").authenticated()
                        .requestMatchers("/api/account-transactions/**").authenticated()
                        .requestMatchers("/api/credit-packs/**").authenticated()
                        .requestMatchers("/api/projects/**").authenticated()

                        // ── Tout le reste : JWT requis ────────────────────
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authenticationProvider(authenticationProvider(passwordEncoder()))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(
                "http://localhost:4200",
                "http://127.0.0.1:4200",
                "http://localhost:57023",
                "http://localhost:8082",
                "https://unobjectivized-nonnaval-adam.ngrok-free.dev/client/payment/callback"
        ));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization", "Content-Disposition"));
        configuration.setAllowCredentials(true);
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
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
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
                response.setHeader("Cross-Origin-Opener-Policy", "same-origin-allow-popups");
                response.setHeader("Cross-Origin-Resource-Policy", "cross-origin");
                filterChain.doFilter(request, response);
            }
        };
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry
                .addResourceHandler("/uploads/**")
                .addResourceLocations("file:uploads/")
                .setCachePeriod(3600);
    }



}