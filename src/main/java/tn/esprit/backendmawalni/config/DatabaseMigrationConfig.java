package tn.esprit.backendmawalni.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Runs lightweight DDL fixes at startup that Hibernate ddl-auto=update won't do.
 * Safe to run multiple times (idempotent).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseMigrationConfig {

    private final JdbcTemplate jdbc;

    @PostConstruct
    public void migrate() {
        // ── notification.type ─────────────────────────────────────────────────
        try {
            jdbc.execute("ALTER TABLE notification MODIFY COLUMN type VARCHAR(60) NOT NULL");
            log.info("[Migration] notification.type column widened to VARCHAR(60)");
        } catch (Exception e) {
            log.debug("[Migration] notification.type alter skipped: {}", e.getMessage());
        }

        // ── chat_message.content → LONGTEXT (pour stocker base64 médias) ──────
        try {
            jdbc.execute("ALTER TABLE chat_message MODIFY COLUMN content LONGTEXT NOT NULL");
            log.info("[Migration] chat_message.content widened to LONGTEXT");
        } catch (Exception e) {
            log.debug("[Migration] chat_message.content alter skipped: {}", e.getMessage());
        }

        // ── blocked_account.status → VARCHAR(30) (PENDING_ADMIN_APPROVAL = 22 chars) ──
        try {
            jdbc.execute("ALTER TABLE blocked_account MODIFY COLUMN status VARCHAR(30) NOT NULL");
            log.info("[Migration] blocked_account.status widened to VARCHAR(30)");
        } catch (Exception e) {
            log.debug("[Migration] blocked_account.status alter skipped: {}", e.getMessage());
        }
    }
}
