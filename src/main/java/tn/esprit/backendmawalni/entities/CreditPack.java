package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

/**
 * CreditPack entity — Credit pack configurable by admin.
 *
 * maxAmount = guarantorAmount × maxRatioOnSalary
 *
 * minGuarantorAmount: minimum amount the guarantor must justify.
 */
@Entity
@Table(name = "credit_pack")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditPack {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long packId;

    /** Pack name */
    @NotBlank(message = "Pack name is required")
    @Size(min = 3, max = 100, message = "Name must be between 3 and 100 characters")
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    /** Sector */
    @NotBlank(message = "Sector is required")
    @Size(min = 3, max = 100, message = "Sector must be between 3 and 100 characters")
    @Column(length = 100)
    private String sector;

    /** Description */
    @NotBlank(message = "Description is required")
    @Size(min = 10, max = 500, message = "Description must be between 10 and 500 characters")
    @Column(length = 500)
    private String description;

    /**
     * Max ratio (0 → 1)
     * maxAmount = guarantorAmount × maxRatioOnSalary
     */
    @NotNull(message = "Maximum ratio is required")
    @Positive(message = "Ratio must be positive")
    @DecimalMax(value = "1.0", message = "Ratio cannot exceed 1 (100%)")
    @Column(nullable = false)
    private Double maxRatioOnSalary;

    /**
     * ★ NEW
     * Minimum guarantor amount
     * (0 or null = no restriction)
     */
    @Column
    private Double minGuarantorAmount;

    /** Dynamic fields */
    @OneToMany(mappedBy = "creditPack", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("creditpack-fields")
    private List<PackFieldDefinition> fields;

    /** Required documents */
    @OneToMany(mappedBy = "creditPack", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("creditpack-required-docs")
    private List<PackRequiredDocument> documents;

    /** Pack creator */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonBackReference("user-creditpacks")
    private User user;
}