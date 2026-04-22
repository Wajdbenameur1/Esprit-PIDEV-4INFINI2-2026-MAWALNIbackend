package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long userId;

    private String name;

    @Column(name = "email", unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    private String address;
    private String numTelephone;
    private String photoUrl;

    // ── Documents KYC (legacy) ─────────────────────────────────────────────────
    private String idCardPhotoUrl;
    private String payslipPhotoUrl;

    // ── New KYC documents ──────────────────────────────────────────────────────
    /** Signature image (PNG only) */
    private String signatureUrl;
    /** CIN – face avant */
    private String idCardFrontUrl;
    /** CIN – face arrière */
    private String idCardBackUrl;

    // ── Bank information ───────────────────────────────────────────────────────
    /** RIB tunisien (20 chiffres) or IBAN */
    private String bankIdentifier;

    /** Document bancaire (relevé, attestation RIB...) uploadé pour vérification */
    private String bankDocumentUrl;

    // ── AI Verification – Identity (CIN) ──────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20) default 'PENDING'")
    private VerificationStatus idVerificationStatus = VerificationStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String idVerificationDetails;

    // ── AI Verification – Bank (RIB format) ───────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20) default 'PENDING'")
    private VerificationStatus bankVerificationStatus = VerificationStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String bankVerificationDetails;

    // ── AI Verification – Payslip + RIB cross-check ───────────────────────────
    /**
     * VERIFIED  = document is a valid payslip AND the RIB on it matches the user's bankIdentifier.
     * REJECTED  = document is not a payslip OR the RIBs do not match.
     * PENDING   = not yet verified (default / reset after a new upload).
     */
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20) default 'PENDING'")
    private VerificationStatus payslipVerificationStatus = VerificationStatus.PENDING;

    /** Full AI JSON response for the payslip + RIB verification. */
    @Column(columnDefinition = "TEXT")
    private String payslipVerificationDetails;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Role role;

    private Double salary;

    @Enumerated(EnumType.STRING)
    private UserStatus status;

    // ── Situation personnelle ───────────────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    private MaritalStatus maritalStatus;

    @Column(columnDefinition = "int default 0")
    private Integer numberOfChildren = 0;

    @Enumerated(EnumType.STRING)
    private HousingStatus housingStatus;

    // ── Auth tokens ────────────────────────────────────────────────────────────
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean emailVerified = false;

    @Column(unique = true)
    private String verificationToken;

    @Column
    private LocalDateTime verificationTokenExpiry;

    @Column(unique = true)
    private String resetPasswordToken;

    @Column
    private LocalDateTime resetPasswordTokenExpiry;

    // ── Relations ──────────────────────────────────────────────────────────────
    @OneToMany(mappedBy = "user") private List<Microloan> loans;
    @OneToMany(mappedBy = "user") @JsonIgnore private List<Complaints> complaints;
    @OneToMany(mappedBy = "user") @JsonIgnore private List<BlockedAccount> blockedAccountList;
    @OneToMany(mappedBy = "user") private List<SupplierCard> supplierCards;
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL) private List<Blog> blogs;
    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL) private CreditScore creditScore;
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL) private List<PartnerEntreprise> partnerEntreprises;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("user-projects") private List<Project> projects;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore private List<Document> documents;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore private List<Revenue> revenues;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore private List<Expenses> expenses;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore private List<FinancialSnapshot> financialSnapshots;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore private List<RiskAssessment> riskAssessments;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore private List<Insurance> insurances;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore private List<Repayment> repayments;
}