package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PackFieldDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Clé du champ obligatoire")
    private String fieldKey;

    @NotBlank(message = "Label obligatoire")
    private String label;

    @NotBlank(message = "Type du champ obligatoire")
    private String fieldType;

    private Boolean required;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "credit_pack_id")
    @JsonBackReference("creditpack-fields")
    private CreditPack creditPack;
}