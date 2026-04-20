package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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

    @NotBlank(message = "L'adresse est obligatoire")
    @Size(min = 4, max = 20, message = "L'adresse doit contenir entre 4 et 20 caractères")
    private String adresse;

    @NotBlank(message = "L'identification est obligatoire")
    @Size(min = 3, max = 10, message = "L'identification doit contenir entre 3 et 10 caractères")
    private String identification;

    @Size(max = 100, message = "Le nom de l'entreprise ne peut pas dépasser 100 caractères")
    private String companyName;

    private String patentePhoto;

    private String rnePhoto;

    @NotBlank(message = "Le secteur est obligatoire")
    @Size(max = 40, message = "Le secteur ne peut pas dépasser 40 caractères")
    private String sector;

    @NotBlank(message = "Le RIB est obligatoire")
    @Pattern(
            regexp = "^[0-9]{20,25}$",
            message = "Le RIB doit contenir uniquement des chiffres (min 20, max 25)"
    )
    private String rib;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties({"partnerEntreprises", "password", "salary",
            "cardAccounts", "loans", "complaints", "blogs", "creditScore",
            "hibernateLazyInitializer", "handler"})
    private User user;

    @OneToMany(mappedBy = "partnerEntreprise",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    @JsonManagedReference
    private List<Service> services;
}