package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.NotificationDTO;
import tn.esprit.backendmawalni.entities.Notification;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.NotificationService;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
public class NotificationController {

    private final NotificationService notifService;
    private final UserRepository      userRepository;

    // ── GET toutes les notifications ──────────────────────────────────────
    @GetMapping
    public ResponseEntity<List<NotificationDTO>> getAll(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(
                notifService.getAll(userId).stream()
                        .map(this::toDTO)
                        .collect(Collectors.toList())
        );
    }

    // ── GET non lues ──────────────────────────────────────────────────────
    @GetMapping("/unread")
    public ResponseEntity<List<NotificationDTO>> getUnread(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(
                notifService.getUnread(userId).stream()
                        .map(this::toDTO)
                        .collect(Collectors.toList())
        );
    }

    // ── GET compteur non lues ─────────────────────────────────────────────
    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> countUnread(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        if (userId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(Map.of("count", notifService.countUnread(userId)));
    }

    // ── PUT marquer une comme lue ─────────────────────────────────────────
    @PutMapping("/{id}/read")
    public ResponseEntity<Void> markRead(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        if (userId == null) return ResponseEntity.status(401).build();
        notifService.markRead(id, userId);
        return ResponseEntity.ok().build();
    }

    // ── PUT tout marquer comme lu ─────────────────────────────────────────
    @PutMapping("/read-all")
    public ResponseEntity<Void> markAllRead(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = resolveUserId(userDetails);
        if (userId == null) return ResponseEntity.status(401).build();
        notifService.markAllRead(userId);
        return ResponseEntity.ok().build();
    }

    // ─── Helper : résoudre l'userId depuis le token JWT ───────────────────
    private Long resolveUserId(UserDetails userDetails) {
        if (userDetails == null) return null;
        return userRepository.findByEmail(userDetails.getUsername())
                .map(User::getUserId)
                .orElse(null);
    }

    // ─── Conversion Notification → DTO (sans User imbriqué) ──────────────
    private NotificationDTO toDTO(Notification n) {
        NotificationDTO dto = new NotificationDTO();
        dto.setNotificationId(n.getNotificationId());
        dto.setType(n.getType() != null ? n.getType().name() : null);
        dto.setTitle(n.getTitle());
        dto.setMessage(n.getMessage());
        dto.setRedirectUrl(n.getRedirectUrl());
        dto.setRead(n.isRead());
        dto.setCreatedAt(n.getCreatedAt());
        dto.setEntityId(n.getEntityId());
        dto.setEntityType(n.getEntityType());
        // Juste l'userId — pas l'entité User complète
        if (n.getUser() != null) {
            dto.setUserId(n.getUser().getUserId());
        }
        return dto;
    }
}