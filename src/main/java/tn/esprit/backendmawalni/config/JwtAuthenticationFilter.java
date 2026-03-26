package tn.esprit.backendmawalni.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tn.esprit.backendmawalni.service.JwtService;

import java.io.IOException;

/**
 * Filtre qui intercepte chaque requête pour vérifier la présence et la validité du JWT
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {


        // 1. Récupération du header Authorization
        final String authHeader = request.getHeader("Authorization");

        // Si pas de header ou header incorrect, on passe au filtre suivant
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // 2. Extraction du token (on enlève "Bearer ")
            final String jwt = authHeader.substring(7);
            
            // 3. Extraction de l'email depuis le token
            final String userEmail = jwtService.extractUsername(jwt);

            // 4. Si email trouvé et utilisateur pas déjà authentifié
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                
                // 5. Chargement des détails de l'utilisateur depuis la DB
                UserDetails userDetails = this.userDetailsService.loadUserByUsername(userEmail);

                // 6. Validation du token
                if (jwtService.validateToken(jwt, userDetails)) {
                    // 7. Création du token d'authentification Spring Security
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );
                    
                    authToken.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request)
                    );
                    
                    // 8. Mise à jour du contexte de sécurité
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception e) {
            // En cas d'erreur (token invalide, expiré, etc.), on log et on continue
            logger.error("Cannot set user authentication: {}", e);
        }

        // 9. On passe au filtre suivant
        filterChain.doFilter(request, response);
    }
}
