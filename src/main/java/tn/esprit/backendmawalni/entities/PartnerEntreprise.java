package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartnerEntreprise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long partnerEntrepriseId;

    private String adresse;

    private String identification;

    private String patentePhoto;

    private String rnePhoto;

    private String sector;

    private String rib;

    // 🔹 Plusieurs entreprises -> 1 User
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonBackReference
    private User user;

    // 🔹 1 entreprise -> plusieurs services
    @OneToMany(mappedBy = "partnerEntreprise",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    @JsonManagedReference
    private List<Service> services;
}
