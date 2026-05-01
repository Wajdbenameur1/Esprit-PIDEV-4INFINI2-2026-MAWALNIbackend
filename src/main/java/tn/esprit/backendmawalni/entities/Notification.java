package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Entité Notification — système générique.
 *
 * @JsonIgnore sur la relation User évite la boucle de sérialisation infinie
 * (Notification → User → [microloans, projects, cards...] → User → ...)
 * qui provoque le 500 Internal Server Error.
 */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "notification",
        indexes = {
                @Index(name = "idx_notif_user_read", columnList = "user_id, is_read"),
                @Index(name = "idx_notif_created",   columnList = "created_at")
        })
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long notificationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private NotificationType type;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(length = 500)
    private String redirectUrl;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // ★ @JsonIgnore : bloque la sérialisation de l'objet User imbriqué
    // qui contient lui-même des listes (microloans, projects, cards...)
    // → évite la boucle infinie → évite le 500 Internal Server Error
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "entity_type", length = 50)
    private String entityType;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // ─── Types de notifications ───────────────────────────────────────────
    public enum NotificationType {
        PROJECT_APPROVED,
        PROJECT_REJECTED,
        PROJECT_PENDING,
        NEW_PROJECT_SUBMITTED,
        NEW_CREDIT_PACK,
        PACK_UPDATED,
        MICROLOAN_APPROVED,
        MICROLOAN_REJECTED,
        SNAPSHOT_GENERATED,
        // ── Repayment ──────────────────────────────────────────────────────
        PAYMENT_REMINDER,
        PAYMENT_CONFIRMED,
        PAYMENT_OVERDUE,
        // ── Insurance ──────────────────────────────────────────────────────
        INSURANCE_RENEWAL_REMINDER,
        INSURANCE_RENEWAL_APPROVED,
        INSURANCE_CANCELLED,
        INSURANCE_CANCELLATION_REQUESTED,   // admin notified
        INSURANCE_RENEWAL_REQUESTED,        // admin notified
        // ── Microloan admin ────────────────────────────────────────────────
        MICROLOAN_SUBMITTED,                // admin notified when client submits
        // ── General ────────────────────────────────────────────────────────
        INFO,
        WARNING,
        SYSTEM,
        CHAT

        }
}