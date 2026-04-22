package tn.esprit.backendmawalni.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.entities.SystemConfig;
import tn.esprit.backendmawalni.repository.SystemConfigRepository;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SystemConfigService {

    private final SystemConfigRepository repo;

    // ── Config keys ───────────────────────────────────────────────────────────
    public static final String MICROLOAN_PENALTY_RATE   = "MICROLOAN_PENALTY_RATE_PER_MONTH";
    public static final String INSURANCE_CANCEL_RATE    = "INSURANCE_CANCELLATION_PENALTY_RATE";

    // ── Default values ────────────────────────────────────────────────────────
    private static final Map<String, String[]> DEFAULTS = Map.of(
        MICROLOAN_PENALTY_RATE, new String[]{"1.25", "Late payment penalty rate per month (% of instalment total)"},
        INSURANCE_CANCEL_RATE,  new String[]{"20.0", "Early cancellation penalty rate (% of remaining premiums)"}
    );

    /** Seed default values on first startup */
    @PostConstruct
    @Transactional
    public void seedDefaults() {
        try {
            DEFAULTS.forEach((key, val) -> {
                if (!repo.existsById(key)) {
                    repo.save(new SystemConfig(key, val[0], val[1]));
                    log.info("[SystemConfig] Seeded default: {} = {}", key, val[0]);
                }
            });
        } catch (Exception e) {
            log.warn("[SystemConfig] Could not seed defaults (table may not exist yet): {}", e.getMessage());
        }
    }

    public double getDouble(String key) {
        return repo.findById(key)
                .map(c -> Double.parseDouble(c.getValue()))
                .orElse(Double.parseDouble(DEFAULTS.getOrDefault(key, new String[]{"0.0"})[0]));
    }

    public List<SystemConfig> getAll() {
        return repo.findAll();
    }

    @Transactional
    public SystemConfig update(String key, String value, String description) {
        SystemConfig cfg = repo.findById(key)
                .orElse(new SystemConfig(key, value, description));
        cfg.setValue(value);
        if (description != null) cfg.setDescription(description);
        return repo.save(cfg);
    }
}
