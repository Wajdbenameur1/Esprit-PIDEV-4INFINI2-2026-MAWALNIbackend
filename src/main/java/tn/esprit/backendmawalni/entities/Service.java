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

    @OneToMany(mappedBy = "service")
    private List<Command> commands;
    @ManyToOne
    @JoinColumn(name = "partnerEntreprise_id")
    private PartnerEntreprise partnerEntreprise;
}
