package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.NotificationService;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository      userRepository;

    /** GET /api/notifications — all notifications for current user */
    @GetMapping
    public ResponseEntity<?> getAll() {
        Long userId = userId();
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(notificationService.getAll(userId));
    }

    /** GET /api/notifications/unread — unread only */
    @GetMapping("/unread")
    public ResponseEntity<?> getUnread() {
        Long userId = userId();
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(notificationService.getUnread(userId));
    }

    /** GET /api/notifications/unread-count */
    @GetMapping("/unread-count")
    public ResponseEntity<?> unreadCount() {
        Long userId = userId();
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(Map.of("count", notificationService.countUnread(userId)));
    }

    /** PUT /api/notifications/read-all — mark all as read */
    @PutMapping("/read-all")
    public ResponseEntity<?> markAllRead() {
        Long userId = userId();
        if (userId == null) return ResponseEntity.status(401).build();
        notificationService.markAllRead(userId);
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read."));
    }

    /** PUT /api/notifications/{id}/read — mark one as read */
    @PutMapping("/{id}/read")
    public ResponseEntity<?> markRead(@PathVariable Long id) {
        Long userId = userId();
        if (userId == null) return ResponseEntity.status(401).build();
        notificationService.markRead(id, userId);
        return ResponseEntity.ok(Map.of("message", "Notification marked as read."));
    }

    /**
     * POST /api/notifications/test
     * Send a test notification to a specific user (for testing only).
     * Body: { "email": "user@example.com", "title": "Test", "message": "Hello!", "type": "INFO" }
     */
    @PostMapping("/test")
    public ResponseEntity<?> sendTestNotification(@RequestBody Map<String, String> body) {
        try {
            String email   = body.getOrDefault("email", "");
            String title   = body.getOrDefault("title", "Test notification");
            String message = body.getOrDefault("message", "This is a test notification.");
            String type    = body.getOrDefault("type", "INFO");
            String link    = body.getOrDefault("link", "/client");

            tn.esprit.backendmawalni.entities.Notification.NotificationType notifType;
            try {
                notifType = tn.esprit.backendmawalni.entities.Notification.NotificationType.valueOf(type);
            } catch (IllegalArgumentException e) {
                notifType = tn.esprit.backendmawalni.entities.Notification.NotificationType.INFO;
            }

            final tn.esprit.backendmawalni.entities.Notification.NotificationType finalType = notifType;
            userRepository.findByEmail(email).ifPresentOrElse(
                user -> notificationService.send(user.getUserId(), finalType, title, message, link),
                () -> { throw new RuntimeException("User not found: " + email); }
            );

            return ResponseEntity.ok(Map.of("message", "Notification sent to " + email));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    private Long userId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) return null;
        return userRepository.findByEmail(auth.getName()).map(u -> u.getUserId()).orElse(null);
    }
}
