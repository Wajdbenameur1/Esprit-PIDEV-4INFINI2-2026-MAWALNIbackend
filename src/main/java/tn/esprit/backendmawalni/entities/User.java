package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.entities.enums.UserStatus;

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
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Role role;
    private Double salary;
    @Enumerated(EnumType.STRING)
    private UserStatus status;

    // Relations existantes
    @OneToMany(mappedBy = "user")
    private List<Microloan> loans;

    @OneToMany(mappedBy = "user")
    @JsonIgnore
    private List<Complaints> complaints;

    @OneToMany(mappedBy = "user")
    @JsonIgnore
    private List<BlockedAccount> blockedAccountList;

    @OneToMany(mappedBy = "user")
    private List<SupplierCard> supplierCards;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    private List<Blog> blogs;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    private CreditScore creditScore;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    private List<PartnerEntreprise> partnerEntreprises;

    // 🔹 Relations avec tes nouvelles entités ameni
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference("user-projects")
    private List<Project> projects;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Document> documents;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Revenue> revenues;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Expenses> expenses;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<FinancialSnapshot> financialSnapshots;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<RiskAssessment> riskAssessments;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Insurance> insurances;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Repayment> repayments;
}
