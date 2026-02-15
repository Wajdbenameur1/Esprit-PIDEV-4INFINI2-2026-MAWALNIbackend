package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Service {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long serviceId;

    private String nameService;

    private String description;

    private BigDecimal price;

    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "service",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    private List<Command> commands;

    // 🔹 Relation avec PartnerEntreprise (Plusieurs services -> 1 PartnerEntreprise)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_entreprise_id", nullable = false)
    private PartnerEntreprise partnerEntreprise;
}