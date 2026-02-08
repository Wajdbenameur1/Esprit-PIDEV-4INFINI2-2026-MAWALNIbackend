package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class CreditScore {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long creditScoreId;

    private Integer scoreValue;

    private LocalDateTime lastUpdated;

    @OneToOne
    @JoinColumn(name = "user_id", unique = true)
    private User user;
}
