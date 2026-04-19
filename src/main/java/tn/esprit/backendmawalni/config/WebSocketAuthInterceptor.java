package tn.esprit.backendmawalni.config;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import tn.esprit.backendmawalni.service.JwtService;

/**
 * ════════════════════════════════════════════════════════════════
 *  INTERCEPTEUR D'AUTHENTIFICATION WEBSOCKET
 * ════════════════════════════════════════════════════════════════
 *
 *  À la connexion STOMP (CONNECT), extrait le JWT depuis le header
 *  "Authorization" et authentifie l'utilisateur comme Principal.
 *
 *  Cela permet à convertAndSendToUser(userId, ...) de router
 *  les messages vers le bon utilisateur connecté.
 *
 *  ⚠️  Adapte JwtUtils et UserDetailsService à tes classes existantes.
 *      Si tu utilises déjà un JwtUtils dans ton projet, garde le même.
 */
@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService          jwtUtils;
    private final UserDetailsService userDetailsService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null) return message;

        // Authentifier uniquement à la connexion STOMP
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {

            String authHeader = accessor.getFirstNativeHeader("Authorization");

            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);

                try {
                    String username = jwtUtils.extractUsername(token);

                    if (username != null) {
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                        if (jwtUtils.validateToken(token, userDetails)) {
                            UsernamePasswordAuthenticationToken auth =
                                    new UsernamePasswordAuthenticationToken(
                                            userDetails, null, userDetails.getAuthorities()
                                    );

                            accessor.setUser(auth);
                        }
                    }
                } catch (Exception ignored) {
                    // Token invalide
                }
            }
        }

        return message;
    }
}