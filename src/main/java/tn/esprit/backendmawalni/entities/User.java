package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.enums.Role;

import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long userId;

    private String name;
    private String email;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String address;
    private String numTelephone;
    private String photoUrl;
    @Enumerated(EnumType.STRING)
    private Role role;
    private Double salary;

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

    @OneToMany(mappedBy = "user")
    private List<Blog> blogs;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    private CreditScore creditScore;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    private List<PartnerEntreprise> partnerEntreprises;

    // 🔹 Relations avec tes nouvelles entités ameni
    @OneToMany(mappedBy = "user")
    private List<Project> projects;

    @OneToMany(mappedBy = "project.user")
    private List<Document> documents;

    @OneToMany(mappedBy = "project.user")
    private List<Revenue> revenues;

    @OneToMany(mappedBy = "project.user")
    private List<Expenses> expenses;

    @OneToMany(mappedBy = "project.user")
    private List<FinancialSnapshot> financialSnapshots;

    @OneToMany(mappedBy = "project.user")
    private List<RiskAssessment> riskAssessments;
    @OneToMany(mappedBy = "user")
    private List<Insurance> insurances;
    @OneToMany(mappedBy = "user")
    private List<Repayment> repayments;


}
