package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.enums.DocumentType;

import java.time.LocalDate;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long documentId;

    @NotNull(message = "Type de document obligatoire")
    @Enumerated(EnumType.STRING)
    private DocumentType documentType;

    @NotBlank(message = "Le chemin du fichier est obligatoire")
    @Size(max = 500, message = "Le chemin du fichier ne doit pas dépasser 500 caractères")
    private String filePath;

    private LocalDate uploadDate;

    @NotNull(message = "Statut de vérification obligatoire")
    private Boolean verified;

    @Size(max = 500, message = "Le commentaire ne doit pas dépasser 500 caractères")
    private String verificationComment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    @JsonBackReference("project-documents")
    @NotNull(message = "Projet obligatoire")
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonBackReference("user-documents")
    @NotNull(message = "Utilisateur obligatoire")
    private User user;

    @PrePersist
    protected void onCreate() {
        uploadDate = LocalDate.now();
        if (verified == null) {
            verified = false;
        }
    }
}