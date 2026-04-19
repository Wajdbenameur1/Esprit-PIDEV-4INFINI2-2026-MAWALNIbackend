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
        try {
            // Widen notification.type column to accept new enum string values
            // (Hibernate won't alter an existing column's length automatically)
            jdbc.execute("ALTER TABLE notification MODIFY COLUMN type VARCHAR(60) NOT NULL");
            log.info("[Migration] notification.type column widened to VARCHAR(60)");
        } catch (Exception e) {
            // Already correct size or column doesn't exist yet — safe to ignore
            log.debug("[Migration] notification.type alter skipped: {}", e.getMessage());
        }
    }
}
