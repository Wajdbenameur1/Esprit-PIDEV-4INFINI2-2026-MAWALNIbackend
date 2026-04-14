package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.entities.Notification;
import tn.esprit.backendmawalni.entities.Notification.NotificationType;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.NotificationRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * ════════════════════════════════════════════════════════════════
 *  SERVICE CENTRAL DE NOTIFICATIONS
 * ════════════════════════════════════════════════════════════════
 *
 *  This service is GENERIC — usable by all modules.
 *
 *  Typical calls from other services:
 *
 *  // Credit pack decision
 *  notificationService.notifyProjectApproved(userId, projectId, "Pack Immobilier");
 *  notificationService.notifyProjectRejected(userId, projectId, "Pack Auto", "Incomplete file");
 *
 *  // New pack (broadcast)
 *  notificationService.notifyNewCreditPack(packId, "Pack Artisan");
 *
 *  // Microloan
 *  notificationService.notifyMicroloanApproved(userId, microloanId);
 *
 *  // Generic
 *  notificationService.send(userId, NotificationType.INFO, "Title", "Message", "/client/...");
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notifRepo;
    private final UserRepository         userRepo;

    // ═════════════════════════════════════════════════════════════════════
    //  PUBLIC API — Specialized methods called by other services
    // ═════════════════════════════════════════════════════════════════════

    /** Credit request APPROVED → notify the client */
    public void notifyProjectApproved(Long userId, Long projectId, String packName) {
        send(
                userId,
                NotificationType.PROJECT_APPROVED,
                "✅ Request approved",
                "Your credit request \"" + packName + "\" has been approved. Check the details.",
                "/client/credit-pack-client?view=" + projectId,
                projectId, "PROJECT"
        );
    }

    /** Credit request REJECTED → notify the client */
    public void notifyProjectRejected(Long userId, Long projectId, String packName, String adminComment) {
        String msg = "Your credit request \"" + packName + "\" has been rejected.";
        if (adminComment != null && !adminComment.isBlank()) {
            msg += " Reason: " + adminComment;
        }
        send(
                userId,
                NotificationType.PROJECT_REJECTED,
                "❌ Request rejected",
                msg,
                "/client/credit-pack-client?view=" + projectId,
                projectId, "PROJECT"
        );
    }

    /** New request submitted → notify admin */
    public void notifyAdminNewProject(Long projectId, String clientName, String packName) {
        // Notify all admins
        userRepo.findAll().stream()
                .filter(u -> u.getRole() != null && "ADMIN".equalsIgnoreCase(u.getRole().name()))
                .forEach(admin -> send(
                        admin.getUserId(),
                        NotificationType.NEW_PROJECT_SUBMITTED,
                        "📋 New request",
                        clientName + " submitted a request for pack \"" + packName + "\".",
                        "/admin/projects",
                        projectId, "PROJECT"
                ));
    }

    /** New pack created → notify ALL clients */
    @Transactional
    public void notifyAllClientsNewPack(Long packId, String packName, String sector) {
        List<User> clients = userRepo.findAll().stream()
                .filter(u -> u.getRole() != null && "CLIENTS".equalsIgnoreCase(u.getRole().name()))
                .toList();

        for (User client : clients) {
            send(
                    client.getUserId(),
                    NotificationType.NEW_CREDIT_PACK,
                    "🆕 New pack available",
                    "A new credit pack is available: \"" + packName
                            + "\"" + (sector != null ? " (sector: " + sector + ")" : "") + ".",
                    "/client/credit-pack-client",
                    packId, "PACK"
            );
        }
    }

    /** Pack updated → notify concerned clients */
    public void notifyPackUpdated(Long packId, String packName) {
        List<User> clients = userRepo.findAll().stream()
                .filter(u -> u.getRole() != null && "CLIENTS".equalsIgnoreCase(u.getRole().name()))
                .toList();

        for (User client : clients) {
            send(
                    client.getUserId(),
                    NotificationType.PACK_UPDATED,
                    "🔄 Pack updated",
                    "The pack \"" + packName + "\" has been updated. Discover the new conditions.",
                    "/client/credit-pack-client",
                    packId, "PACK"
            );
        }
    }

    /** Microloan approved */
    public void notifyMicroloanApproved(Long userId, Long microloanId) {
        send(
                userId,
                NotificationType.MICROLOAN_APPROVED,
                "✅ Microloan approved",
                "Your microloan request has been approved. Check the details.",
                "/client/microloans/" + microloanId + "/plan",
                microloanId, "MICROLOAN"
        );
    }

    /** Microloan rejected */
    public void notifyMicroloanRejected(Long userId, Long microloanId, String reason) {
        String msg = "Your microloan request has been rejected.";
        if (reason != null && !reason.isBlank()) msg += " Reason: " + reason;
        send(
                userId,
                NotificationType.MICROLOAN_REJECTED,
                "❌ Microloan rejected",
                msg,
                "/client/microloans",
                microloanId, "MICROLOAN"
        );
    }

    /** Financial report generated */
    public void notifySnapshotGenerated(Long userId, Long projectId, String projectName) {
        send(
                userId,
                NotificationType.SNAPSHOT_GENERATED,
                "📊 Financial report available",
                "A financial report has been generated for project \"" + projectName + "\".",
                "/client/financial-dashboard?projectId=" + projectId,
                projectId, "PROJECT"
        );
    }

    /** Generic INFO notification */
    public void notifyInfo(Long userId, String title, String message, String redirectUrl) {
        send(userId, NotificationType.INFO, title, message, redirectUrl, null, null);
    }

    // ═════════════════════════════════════════════════════════════════════
    //  NOTIFICATION MANAGEMENT
    // ═════════════════════════════════════════════════════════════════════

    /** All notifications for a user */
    public List<Notification> getAll(Long userId) {
        return notifRepo.findByUser_UserIdOrderByCreatedAtDesc(userId);
    }

    /** Unread notifications for a user */
    public List<Notification> getUnread(Long userId) {
        return notifRepo.findByUser_UserIdAndReadFalseOrderByCreatedAtDesc(userId);
    }

    /** Unread count */
    public long countUnread(Long userId) {
        return notifRepo.countByUser_UserIdAndReadFalse(userId);
    }

    /** Mark a notification as read */
    @Transactional
    public void markRead(Long notifId, Long userId) {
        notifRepo.markReadById(notifId, userId);
    }

    /** Mark all as read */
    @Transactional
    public void markAllRead(Long userId) {
        notifRepo.markAllReadByUser(userId);
    }

    // ═════════════════════════════════════════════════════════════════════
    //  INTERNAL CREATION METHOD
    // ═════════════════════════════════════════════════════════════════════

    /**
     * Creates and saves a notification.
     * Called by all public methods.
     */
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
        return notifRepo.save(notif);
    }

    /** Surcharge simple (sans entityId) */
    public Notification send(Long userId, NotificationType type,
                             String title, String message, String redirectUrl) {
        return send(userId, type, title, message, redirectUrl, null, null);
    }

    // ═════════════════════════════════════════════════════════════════════
    //  AUTOMATIC CLEANUP
    // ═════════════════════════════════════════════════════════════════════

    /** Deletes read notifications older than 30 days — runs every night at 2am */
    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void cleanOldNotifications() {
        notifRepo.deleteOldRead(LocalDateTime.now().minusDays(30));
    }
}