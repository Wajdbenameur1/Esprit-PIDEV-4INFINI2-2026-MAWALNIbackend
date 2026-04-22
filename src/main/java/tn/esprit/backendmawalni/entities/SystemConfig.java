package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;

/**
 * Key-value store for admin-configurable system parameters.
 * Keys: MICROLOAN_PENALTY_RATE_PER_MONTH, INSURANCE_CANCELLATION_PENALTY_RATE
 */
@Entity
@Table(name = "system_config")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SystemConfig {

    @Id
    @Column(name = "config_key", length = 100)
    private String key;

    @Column(name = "config_value", nullable = false)
    private String value;

    @Column(name = "description", length = 300)
    private String description;
}
