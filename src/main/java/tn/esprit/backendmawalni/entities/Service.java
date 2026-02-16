package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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

    @ManyToOne
    @JoinColumn(name = "partner_entreprise_id", nullable = false)
    private PartnerEntreprise partnerEntreprise;
}