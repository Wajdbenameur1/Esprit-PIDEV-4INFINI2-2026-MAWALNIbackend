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
public class Expenses {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long expenseId;

    @NotBlank(message = "La catégorie est obligatoire")
    @Size(min = 3, max = 100, message = "La catégorie doit contenir entre 3 et 100 caractères")
    private String category;

    @NotNull(message = "Le montant est obligatoire")
    @Positive(message = "Le montant doit être supérieur à 0")
    @DecimalMax(value = "1000000000", message = "Montant trop élevé")
    private Double amount;

    // 🔒 Date générée automatiquement
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(nullable = false, updatable = false)
    private LocalDate date;

    @NotNull(message = "Le statut récurrent est obligatoire")
    private Boolean recurring;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    @NotNull(message = "Le projet est obligatoire")
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @NotNull(message = "L'utilisateur est obligatoire")
    private User user;

    // ✅ Date automatique lors de l'insertion
    @PrePersist
    protected void onCreate() {
        this.date = LocalDate.now();

        if (this.recurring == null) {
            this.recurring = false;
        }
    }
}