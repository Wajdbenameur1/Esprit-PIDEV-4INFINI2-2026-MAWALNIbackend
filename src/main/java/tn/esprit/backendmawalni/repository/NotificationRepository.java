package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /** Toutes les notifications d'un utilisateur, les plus récentes d'abord */
    List<Notification> findByUser_UserIdOrderByCreatedAtDesc(Long userId);

    /** Notifications non lues d'un utilisateur */
    List<Notification> findByUser_UserIdAndReadFalseOrderByCreatedAtDesc(Long userId);

    /** Compter les non lues */
    long countByUser_UserIdAndReadFalse(Long userId);

    /** Marquer toutes les notifs d'un user comme lues */
    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.user.userId = :userId")
    void markAllReadByUser(@Param("userId") Long userId);

    /** Marquer une notif spécifique comme lue */
    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.notificationId = :id AND n.user.userId = :userId")
    void markReadById(@Param("id") Long id, @Param("userId") Long userId);

    /** Supprimer les anciennes notifs lues (> 30 jours) — pour nettoyage schedulé */
    @Modifying
    @Query("DELETE FROM Notification n WHERE n.read = true AND n.createdAt < :cutoff")
    void deleteOldRead(@Param("cutoff") java.time.LocalDateTime cutoff);

    /** Vérifier si une notification existe déjà pour éviter les doublons */
    boolean existsByUser_UserIdAndEntityIdAndEntityTypeAndTitle(
            Long userId,
            Long entityId,
            String entityType,
            String title
    );


}