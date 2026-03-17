package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
public class Revenue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long revenueId;

    @NotBlank(message = "La source du revenu est obligatoire")
    @Size(min = 3, max = 100)
    private String source;

    @NotNull(message = "Le montant est obligatoire")
    @Positive(message = "Le montant doit être supérieur à 0")
    private Double amount;

    // ❗ Empêche le client d’envoyer la date en JSON
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(updatable = false, nullable = false)
    private LocalDate date;

    @NotNull(message = "Statut récurrent obligatoire")
    private Boolean recurring;

    @ManyToOne
    @JoinColumn(name = "project_id", nullable = false)
    @NotNull(message = "Projet obligatoire")
    private Project project;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    @NotNull(message = "Utilisateur obligatoire")
    private User user;

    // 🔥 Date système automatique
    @PrePersist
    protected void onCreate() {
        this.date = LocalDate.now();
        if (recurring == null) {
            recurring = false;
        }
    }



}
