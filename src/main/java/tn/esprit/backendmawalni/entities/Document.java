package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;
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

    @Enumerated(EnumType.STRING)
    private DocumentType documentType;

    private String filePath;
    private LocalDate uploadDate;
    private Boolean verified;
    private String verificationComment;

    @ManyToOne
    @JoinColumn(name = "project_id")
    private Project project;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
}
