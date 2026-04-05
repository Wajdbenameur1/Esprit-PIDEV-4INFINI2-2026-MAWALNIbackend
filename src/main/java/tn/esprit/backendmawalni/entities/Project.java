package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Entité Project — Demande de crédit
 *
 * maxAmount = guarantorAmount × pack.maxRatioOnSalary
 */
@Entity
@Table(name = "project")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long projectId;

    @NotBlank(message = "Nom du projet obligatoire")
    @Size(min = 3, max = 150)
    @Column(length = 150)
    private String projectName;

    @NotBlank(message = "Statut obligatoire")
    @Size(max = 50)
    @Column(nullable = false, length = 50)
    private String status;

    /**
     * ★ NOUVEAU
     * Montant garant déclaré
     */
    @PositiveOrZero(message = "Le montant garant doit être positif")
    @Column
    private Double guarantorAmount;

    /**
     * ★ NOUVEAU
     * Montant max accordable
     */
    @PositiveOrZero(message = "Le montant max doit être positif")
    @Column
    private Double maxAmount;

    /**
     * Ancien champ (compatibilité)
     */


    private LocalDateTime requestDate;
    private LocalDateTime decisionDate;

    @NotNull(message = "Confirmation client obligatoire")
    private Boolean clientConfirmation;

    @Size(max = 500)
    @Column(columnDefinition = "TEXT")
    private String adminComment;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Lob
    @Size(max = 5000)
    private String dynamicFields;

    /** Relation pack */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "credit_pack_id")
    @NotNull(message = "Pack obligatoire")
    private CreditPack creditPack;

    /** Relation user */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonBackReference("user-projects")
    @NotNull(message = "Utilisateur obligatoire")
    private User user;

    /** Documents */
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("project-documents")
    private List<Document> documents;

    /** Création */
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        requestDate = LocalDateTime.now();

        if (clientConfirmation == null) {
            clientConfirmation = false;
        }
    }

    /** Update */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}