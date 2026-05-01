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
 *    /user/queue/notificationsz
 *  Spring résout automatiquement l'userId depuis le Principal JWT.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    // 50 MB — pour supporter les médias base64 (images, audio, PDF)
    private static final int MAX_MSG_SIZE = 50 * 1024 * 1024;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry
                .addEndpoint("/ws")
                .setAllowedOriginPatterns("http://localhost:4200", "http://localhost:*")
                .withSockJS()
                .setMessageCodec(null)
                .setHttpMessageCacheSize(1000)
                .setStreamBytesLimit(MAX_MSG_SIZE)
                .setHttpMessageCacheSize(1000)
                .setDisconnectDelay(30 * 1000);
    }

    @Override
    public void configureWebSocketTransport(
            org.springframework.web.socket.config.annotation.WebSocketTransportRegistration registration) {
        registration
                .setMessageSizeLimit(MAX_MSG_SIZE)
                .setSendBufferSizeLimit(MAX_MSG_SIZE)
                .setSendTimeLimit(60 * 1000);
    }
}