package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.enums.DocumentType;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PackRequiredDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Required document type is mandatory")
    @Enumerated(EnumType.STRING)
    private DocumentType documentType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "credit_pack_id")
    @JsonBackReference("creditpack-required-docs")
    private CreditPack creditPack;
}