package tn.esprit.backendmawalni.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * ════════════════════════════════════════════════════════════════
 *  CONFIGURATION WEBSOCKET / STOMP
 * ════════════════════════════════════════════════════════════════
 *
 *  Point d'entrée WebSocket : ws://localhost:8082/ws  (ou /ws avec SockJS)
 *
 *  Destinations :
 *    - /app/...              → messages entrants vers @MessageMapping
 *    - /topic/...            → broadcast (tous les utilisateurs)
 *    - /user/{userId}/queue/notifications  → message privé par user
 *
 *  Le frontend Angular s'abonne à :
 *    /user/queue/notifications
 *  Spring résout automatiquement l'userId depuis le Principal JWT.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Broker en mémoire pour les destinations /topic et /queue
        config.enableSimpleBroker("/topic", "/queue");
        // Préfixe pour les messages envoyés par le client vers le serveur
        config.setApplicationDestinationPrefixes("/app");
        // Préfixe utilisé par convertAndSendToUser()
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry
                .addEndpoint("/ws")
                .setAllowedOriginPatterns("http://localhost:4200", "http://localhost:*")
                // SockJS = fallback HTTP long-polling si le navigateur ne supporte pas WS
                .withSockJS();
    }
}