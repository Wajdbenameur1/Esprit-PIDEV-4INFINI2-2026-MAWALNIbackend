package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

/**
 * Entité CreditPack — Pack de crédit configurable par l'admin.
 *
 * maxAmount = guarantorAmount × maxRatioOnSalary
 *
 * minGuarantorAmount : montant minimum que le garant doit justifier.
 */
@Entity
@Table(name = "credit_pack")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditPack {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long packId;

    /** Nom du pack */
    @NotBlank(message = "Le nom du pack est obligatoire")
    @Size(min = 3, max = 100, message = "Le nom doit contenir entre 3 et 100 caractères")
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    /** Secteur */
    @NotBlank(message = "Le secteur est obligatoire")
    @Size(min = 3, max = 100, message = "Le secteur doit contenir entre 3 et 100 caractères")
    @Column(length = 100)
    private String sector;

    /** Description */
    @NotBlank(message = "La description est obligatoire")
    @Size(min = 10, max = 500, message = "La description doit contenir entre 10 et 500 caractères")
    @Column(length = 500)
    private String description;

    /**
     * Ratio max (0 → 1)
     * maxAmount = guarantorAmount × maxRatioOnSalary
     */
    @NotNull(message = "Le ratio maximum est obligatoire")
    @Positive(message = "Le ratio doit être positif")
    @DecimalMax(value = "1.0", message = "Le ratio ne peut pas dépasser 1 (100%)")
    @Column(nullable = false)
    private Double maxRatioOnSalary;

    /**
     * ★ NOUVEAU
     * Montant minimum du garant
     * (0 ou null = pas de restriction)
     */
    @Column
    private Double minGuarantorAmount;

    /** Champs dynamiques */
    @OneToMany(mappedBy = "creditPack", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("creditpack-fields")
    private List<PackFieldDefinition> fields;

    /** Documents requis */
    @OneToMany(mappedBy = "creditPack", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("creditpack-required-docs")
    private List<PackRequiredDocument> documents;

    /** Créateur du pack */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonBackReference("user-creditpacks")
    private User user;
}