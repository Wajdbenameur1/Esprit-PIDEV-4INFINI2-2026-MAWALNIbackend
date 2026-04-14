package tn.esprit.backendmawalni.dto;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * DTO de réponse pour les notifications.
 * Évite la boucle JSON infinie causée par la sérialisation
 * de l'entité Notification → User → (toutes les relations User).
 */
@Data
public class NotificationDTO {

    private Long          notificationId;
    private String        type;
    private String        title;
    private String        message;
    private String        redirectUrl;
    private boolean       read;
    private LocalDateTime createdAt;
    private Long          entityId;
    private String        entityType;
    // Pas de User imbriqué — userId suffit si nécessaire
    private Long          userId;
}