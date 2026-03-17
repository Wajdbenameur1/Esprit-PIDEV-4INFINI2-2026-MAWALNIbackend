package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long projectId;

    @NotBlank(message = "Nom du projet obligatoire")
    @Size(min = 3, max = 150, message = "Le nom doit contenir entre 3 et 150 caractères")
    private String projectName;

    @NotBlank(message = "Statut obligatoire")
    @Size(max = 50)
    private String status;

    @PositiveOrZero(message = "Le montant calculé doit être positif")
    private Double calculatedMaxAmount;

    private LocalDateTime requestDate;
    private LocalDateTime decisionDate;

    @NotNull(message = "Confirmation client obligatoire")
    private Boolean clientConfirmation;

    @Size(max = 500, message = "Le commentaire admin ne doit pas dépasser 500 caractères")
    private String adminComment;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Lob
    @Size(max = 5000, message = "Les champs dynamiques sont trop longs")
    private String dynamicFields;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "credit_pack_id")
    @NotNull(message = "Pack obligatoire")
    private CreditPack creditPack;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonBackReference("user-projects")
    @NotNull(message = "Utilisateur obligatoire")
    private User user;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("project-documents")
    private List<Document> documents;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        requestDate = LocalDateTime.now();

        if (clientConfirmation == null) {
            clientConfirmation = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}