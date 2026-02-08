package tn.esprit.backendmawalni.entities;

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

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
    @OneToMany(mappedBy = "partnerEntreprise")
    private List<Service> services;
}

