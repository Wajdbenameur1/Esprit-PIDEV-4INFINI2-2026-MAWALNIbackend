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
 *  Ce service est GÉNÉRIQUE — utilisable par tous les modules.
 *
 *  Appels typiques depuis les autres services :
 *
 *  // Décision crédit pack
 *  notificationService.notifyProjectApproved(userId, projectId, "Pack Immobilier");
 *  notificationService.notifyProjectRejected(userId, projectId, "Pack Auto", "Dossier incomplet");
 *
 *  // Nouveau pack (broadcast)
 *  notificationService.notifyNewCreditPack(packId, "Pack Artisan");
 *
 *  // Microloan
 *  notificationService.notifyMicroloanApproved(userId, microloanId);
 *
 *  // Générique
 *  notificationService.send(userId, NotificationType.INFO, "Titre", "Message", "/client/...");
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notifRepo;
    private final UserRepository         userRepo;

    // ═════════════════════════════════════════════════════════════════════
    //  API PUBLIQUE — Méthodes spécialisées appelées par les autres services
    // ═════════════════════════════════════════════════════════════════════

    /** Demande de crédit APPROUVÉE → notifier le client */
    public void notifyProjectApproved(Long userId, Long projectId, String packName) {
        send(
                userId,
                NotificationType.PROJECT_APPROVED,
                "✅ Demande approuvée",
                "Votre demande de crédit \"" + packName + "\" a été approuvée. Consultez les détails.",
                "/client/credit-pack-client?view=" + projectId,
                projectId, "PROJECT"
        );
    }

    /** Demande de crédit REJETÉE → notifier le client */
    public void notifyProjectRejected(Long userId, Long projectId, String packName, String adminComment) {
        String msg = "Votre demande de crédit \"" + packName + "\" a été rejetée.";
        if (adminComment != null && !adminComment.isBlank()) {
            msg += " Motif : " + adminComment;
        }
        send(
                userId,
                NotificationType.PROJECT_REJECTED,
                "❌ Demande rejetée",
                msg,
                "/client/credit-pack-client?view=" + projectId,
                projectId, "PROJECT"
        );
    }

    /** Nouvelle demande soumise → notifier l'admin */
    public void notifyAdminNewProject(Long projectId, String clientName, String packName) {
        // Notifier tous les admins
        userRepo.findAll().stream()
                .filter(u -> u.getRole() != null && "ADMIN".equalsIgnoreCase(u.getRole().name()))
                .forEach(admin -> send(
                        admin.getUserId(),
                        NotificationType.NEW_PROJECT_SUBMITTED,
                        "📋 Nouvelle demande",
                        clientName + " a soumis une demande pour le pack \"" + packName + "\".",
                        "/admin/projects",
                        projectId, "PROJECT"
                ));
    }

    /** Nouveau pack créé → notifier TOUS les clients */
    @Transactional
    public void notifyAllClientsNewPack(Long packId, String packName, String sector) {
        List<User> clients = userRepo.findAll().stream()
                .filter(u -> u.getRole() != null && "CLIENTS".equalsIgnoreCase(u.getRole().name()))
                .toList();

        for (User client : clients) {
            send(
                    client.getUserId(),
                    NotificationType.NEW_CREDIT_PACK,
                    "🆕 Nouveau pack disponible",
                    "Un nouveau pack de crédit est disponible : \"" + packName
                            + "\"" + (sector != null ? " (secteur : " + sector + ")" : "") + ".",
                    "/client/credit-pack-client",
                    packId, "PACK"
            );
        }
    }

    /** Pack mis à jour → notifier les clients concernés */
    public void notifyPackUpdated(Long packId, String packName) {
        List<User> clients = userRepo.findAll().stream()
                .filter(u -> u.getRole() != null && "CLIENTS".equalsIgnoreCase(u.getRole().name()))
                .toList();

        for (User client : clients) {
            send(
                    client.getUserId(),
                    NotificationType.PACK_UPDATED,
                    "🔄 Pack mis à jour",
                    "Le pack \"" + packName + "\" a été mis à jour. Découvrez les nouvelles conditions.",
                    "/client/credit-pack-client",
                    packId, "PACK"
            );
        }
    }

    /** Microloan approuvé */
    public void notifyMicroloanApproved(Long userId, Long microloanId) {
        send(
                userId,
                NotificationType.MICROLOAN_APPROVED,
                "✅ Microloan approuvé",
                "Votre demande de microloan a été approuvée. Consultez les détails.",
                "/client/microloans/" + microloanId + "/plan",
                microloanId, "MICROLOAN"
        );
    }

    /** Microloan rejeté */
    public void notifyMicroloanRejected(Long userId, Long microloanId, String reason) {
        String msg = "Votre demande de microloan a été rejetée.";
        if (reason != null && !reason.isBlank()) msg += " Motif : " + reason;
        send(
                userId,
                NotificationType.MICROLOAN_REJECTED,
                "❌ Microloan rejeté",
                msg,
                "/client/microloans",
                microloanId, "MICROLOAN"
        );
    }

    /** Rapport financier généré */
    public void notifySnapshotGenerated(Long userId, Long projectId, String projectName) {
        send(
                userId,
                NotificationType.SNAPSHOT_GENERATED,
                "📊 Rapport financier disponible",
                "Un rapport financier a été généré pour le projet \"" + projectName + "\".",
                "/client/financial-dashboard?projectId=" + projectId,
                projectId, "PROJECT"
        );
    }

    /** Notification générique INFO */
    public void notifyInfo(Long userId, String title, String message, String redirectUrl) {
        send(userId, NotificationType.INFO, title, message, redirectUrl, null, null);
    }

    // ═════════════════════════════════════════════════════════════════════
    //  GESTION DES NOTIFICATIONS
    // ═════════════════════════════════════════════════════════════════════

    /** Toutes les notifications d'un user */
    public List<Notification> getAll(Long userId) {
        return notifRepo.findByUser_UserIdOrderByCreatedAtDesc(userId);
    }

    /** Notifications non lues d'un user */
    public List<Notification> getUnread(Long userId) {
        return notifRepo.findByUser_UserIdAndReadFalseOrderByCreatedAtDesc(userId);
    }

    /** Nombre de non lues */
    public long countUnread(Long userId) {
        return notifRepo.countByUser_UserIdAndReadFalse(userId);
    }

    /** Marquer une notification comme lue */
    @Transactional
    public void markRead(Long notifId, Long userId) {
        notifRepo.markReadById(notifId, userId);
    }

    /** Marquer toutes comme lues */
    @Transactional
    public void markAllRead(Long userId) {
        notifRepo.markAllReadByUser(userId);
    }

    // ═════════════════════════════════════════════════════════════════════
    //  MÉTHODE INTERNE DE CRÉATION
    // ═════════════════════════════════════════════════════════════════════

    /**
     * Crée et sauvegarde une notification.
     * Appelée par toutes les méthodes publiques.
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
    //  NETTOYAGE AUTOMATIQUE
    // ═════════════════════════════════════════════════════════════════════

    /** Supprime les notifs lues de plus de 30 jours — tourne chaque nuit à 2h */
    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void cleanOldNotifications() {
        notifRepo.deleteOldRead(LocalDateTime.now().minusDays(30));
    }
}