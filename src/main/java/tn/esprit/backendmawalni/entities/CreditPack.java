package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreditPack {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long packId;

    @NotBlank(message = "Le nom du pack est obligatoire")
    @Size(min = 3, max = 100, message = "Le nom doit contenir entre 3 et 100 caractères")
    private String name;

    @NotBlank(message = "Le secteur est obligatoire")
    @Size(min = 3, max = 100, message = "Le secteur doit contenir entre 3 et 100 caractères")
    private String sector;

    @NotBlank(message = "La description est obligatoire")
    @Size(min = 10, max = 500, message = "La description doit contenir entre 10 et 500 caractères")
    private String description;

    @NotNull(message = "Le ratio maximum est obligatoire")
    @Positive(message = "Le ratio doit être positif")
    @DecimalMax(value = "1.0", message = "Le ratio ne peut pas dépasser 1 (100%)")
    private Double maxRatioOnSalary;

    @OneToMany(mappedBy = "creditPack", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("creditpack-fields")
    private List<PackFieldDefinition> fields;

    @OneToMany(mappedBy = "creditPack", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("creditpack-required-docs")
    private List<PackRequiredDocument> documents;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonBackReference("user-creditpacks")
    private User user;
}