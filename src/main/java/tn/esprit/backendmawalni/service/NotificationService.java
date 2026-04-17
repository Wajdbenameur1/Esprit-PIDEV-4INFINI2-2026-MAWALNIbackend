package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.NotificationDTO;
import tn.esprit.backendmawalni.entities.Notification;
import tn.esprit.backendmawalni.entities.Notification.NotificationType;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.NotificationRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * ════════════════════════════════════════════════════════════════
 *  SERVICE CENTRAL DE NOTIFICATIONS — CORRECTION WEBSOCKET
 * ════════════════════════════════════════════════════════════════
 *
 *  ★ BUG CORRIGÉ :
 *  ─────────────────────────────────────────────────────────────
 *  Avant  : convertAndSendToUser(userId.toString(), ...)
 *           → cherche le Principal nommé "3" → introuvable → message perdu
 *
 *  Après  : convertAndSendToUser(user.getEmail(), ...)
 *           → cherche le Principal nommé "user@mail.com"
 *           → correspond exactement au username injecté par
 *             WebSocketAuthInterceptor (UserDetails.getUsername() = email)
 *           → message livré instantanément ✅
 *
 *  Le frontend Angular s'abonne à /user/queue/notifications
 *  Spring route vers /user/{email}/queue/notifications automatiquement.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notifRepo;
    private final UserRepository         userRepo;
    private final SimpMessagingTemplate  messagingTemplate;

    // ═════════════════════════════════════════════════════════════════════
    //  PUBLIC API — inchangée
    // ═════════════════════════════════════════════════════════════════════

    public void notifyProjectApproved(Long userId, Long projectId, String packName) {
        send(userId, NotificationType.PROJECT_APPROVED,
                "✅ Request approved",
                "Your credit request \"" + packName + "\" has been approved. Check the details.",
                "/client/credit-pack-client?view=" + projectId,
                projectId, "PROJECT");
    }

    public void notifyProjectRejected(Long userId, Long projectId, String packName, String adminComment) {
        String msg = "Your credit request \"" + packName + "\" has been rejected.";
        if (adminComment != null && !adminComment.isBlank()) msg += " Reason: " + adminComment;
        send(userId, NotificationType.PROJECT_REJECTED,
                "❌ Request rejected", msg,
                "/client/credit-pack-client?view=" + projectId,
                projectId, "PROJECT");
    }

    public void notifyAdminNewProject(Long projectId, String clientName, String packName) {
        userRepo.findAll().stream()
                .filter(u -> u.getRole() != null && "ADMIN".equalsIgnoreCase(u.getRole().name()))
                .forEach(admin -> send(admin.getUserId(), NotificationType.NEW_PROJECT_SUBMITTED,
                        "📋 New request",
                        clientName + " submitted a request for pack \"" + packName + "\".",
                        "/admin/projects", projectId, "PROJECT"));
    }

    @Transactional
    public void notifyAllClientsNewPack(Long packId, String packName, String sector) {
        userRepo.findAll().stream()
                .filter(u -> u.getRole() != null && "CLIENTS".equalsIgnoreCase(u.getRole().name()))
                .forEach(client -> send(client.getUserId(), NotificationType.NEW_CREDIT_PACK,
                        "🆕 New pack available",
                        "A new credit pack is available: \"" + packName + "\""
                                + (sector != null ? " (sector: " + sector + ")" : "") + ".",
                        "/client/credit-pack-client", packId, "PACK"));
    }

    public void notifyPackUpdated(Long packId, String packName) {
        userRepo.findAll().stream()
                .filter(u -> u.getRole() != null && "CLIENTS".equalsIgnoreCase(u.getRole().name()))
                .forEach(client -> send(client.getUserId(), NotificationType.PACK_UPDATED,
                        "🔄 Pack updated",
                        "The pack \"" + packName + "\" has been updated. Discover the new conditions.",
                        "/client/credit-pack-client", packId, "PACK"));
    }

    public void notifyMicroloanApproved(Long userId, Long microloanId) {
        send(userId, NotificationType.MICROLOAN_APPROVED,
                "✅ Microloan approved",
                "Your microloan request has been approved. Check the details.",
                "/client/microloans/" + microloanId + "/plan",
                microloanId, "MICROLOAN");
    }

    public void notifyMicroloanRejected(Long userId, Long microloanId, String reason) {
        String msg = "Your microloan request has been rejected.";
        if (reason != null && !reason.isBlank()) msg += " Reason: " + reason;
        send(userId, NotificationType.MICROLOAN_REJECTED,
                "❌ Microloan rejected", msg,
                "/client/microloans", microloanId, "MICROLOAN");
    }

    public void notifySnapshotGenerated(Long userId, Long projectId, String projectName) {
        send(userId, NotificationType.SNAPSHOT_GENERATED,
                "📊 Financial report available",
                "A financial report has been generated for project \"" + projectName + "\".",
                "/client/financial-dashboard?projectId=" + projectId,
                projectId, "PROJECT");
    }

    public void notifyInfo(Long userId, String title, String message, String redirectUrl) {
        send(userId, NotificationType.INFO, title, message, redirectUrl, null, null);
    }

    // ═════════════════════════════════════════════════════════════════════
    //  GESTION DES NOTIFICATIONS (inchangée)
    // ═════════════════════════════════════════════════════════════════════

    public List<Notification> getAll(Long userId) {
        return notifRepo.findByUser_UserIdOrderByCreatedAtDesc(userId);
    }

    public List<Notification> getUnread(Long userId) {
        return notifRepo.findByUser_UserIdAndReadFalseOrderByCreatedAtDesc(userId);
    }

    public long countUnread(Long userId) {
        return notifRepo.countByUser_UserIdAndReadFalse(userId);
    }

    @Transactional
    public void markRead(Long notifId, Long userId) {
        notifRepo.markReadById(notifId, userId);
    }

    @Transactional
    public void markAllRead(Long userId) {
        notifRepo.markAllReadByUser(userId);
    }

    // ═════════════════════════════════════════════════════════════════════
    //  ★ MÉTHODE CENTRALE CORRIGÉE
    // ═════════════════════════════════════════════════════════════════════

    @Transactional
    public Notification send(Long userId, NotificationType type,
                             String title, String message,
                             String redirectUrl,
                             Long entityId, String entityType) {

        User user = userId != null ? userRepo.findById(userId).orElse(null) : null;

        Notification notif = new Notification();
        notif.setType(type);
        notif.setTitle(title);
        notif.setMessage(message);
        notif.setRedirectUrl(redirectUrl);
        notif.setRead(false);
        notif.setUser(user);
        notif.setEntityId(entityId);
        notif.setEntityType(entityType);

        Notification saved = notifRepo.save(notif);

        // ════════════════════════════════════════════════════════════
        //  ★ CORRECTION CLÉE :
        //  On envoie vers user.getEmail() et NON vers userId.toString()
        //
        //  Pourquoi ?
        //  WebSocketAuthInterceptor crée le Principal depuis UserDetails.
        //  UserDetails.getUsername() retourne l'EMAIL (voir CustomUserDetailsService).
        //  Spring stocke la session WS sous la clé = username = email.
        //  convertAndSendToUser("3", ...) → cherche "3" → personne → perdu.
        //  convertAndSendToUser("user@mail.com", ...) → trouvé → livré ✅
        // ════════════════════════════════════════════════════════════
        if (user != null && user.getEmail() != null) {
            try {
                messagingTemplate.convertAndSendToUser(
                        user.getEmail(),           // ← EMAIL, pas userId
                        "/queue/notifications",
                        toDTO(saved)
                );
            } catch (Exception e) {
                // Utilisateur non connecté en WS — la notif est en BDD, pas de panique
            }
        }

        return saved;
    }

    public Notification send(Long userId, NotificationType type,
                             String title, String message, String redirectUrl) {
        return send(userId, type, title, message, redirectUrl, null, null);
    }

    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void cleanOldNotifications() {
        notifRepo.deleteOldRead(LocalDateTime.now().minusDays(30));
    }

    // ─────────────────────────────────────────────────────────────────────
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
        if (n.getUser() != null) dto.setUserId(n.getUser().getUserId());
        return dto;
    }
}