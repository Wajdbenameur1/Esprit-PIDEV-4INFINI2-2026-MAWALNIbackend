package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Service {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long serviceId;

    @NotBlank(message = "Le nom du service est obligatoire")
    @Size(min = 4, max = 100, message = "Le nom doit contenir entre 4 et 100 caractères")
    private String nameService;

    @NotBlank(message = "La description est obligatoire")
    @Size(min = 10, max = 200, message = "La description doit contenir entre 10 et 200 caractères")
    private String description;

    @NotNull(message = "Le prix est obligatoire")
    @DecimalMin(value = "0.01", message = "Le prix doit être supérieur à 0")
    @Digits(integer = 10, fraction = 2, message = "Le prix doit avoir au maximum 2 décimales")
    private BigDecimal price;

    private LocalDateTime createdAt;

    // ── Image ─────────────────────────────────────────────────────────────────
    @Lob
    @JsonIgnore
    @Column(name = "image_data", columnDefinition = "LONGBLOB")
    private byte[] imageData;

    @Column(name = "image_type")
    private String imageType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_entreprise_id", nullable = false)
    @JsonBackReference
    private PartnerEntreprise partnerEntreprise;

    @Column(nullable = false)
    private Integer stockInitial = 0;

    @Column(length = 100)
    private String category;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}