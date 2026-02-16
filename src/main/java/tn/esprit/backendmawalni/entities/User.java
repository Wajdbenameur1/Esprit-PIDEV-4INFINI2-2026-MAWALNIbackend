package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.enums.Role;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "user")   // ← assure-toi que le nom correspond exactement à ta table
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long userId;

    private String name;
    private String email;
    private String password;
    private String address;
    private String numTelephone;
    private String photoUrl;

    @Enumerated(EnumType.STRING)
    private Role role;

    private Double salary;

    // ────────────────────────────────────────────────
    // Relations DIRECTES et logiques avec User
    // (celles qui ont un @ManyToOne vers User dans l'autre entité)
    // ────────────────────────────────────────────────

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<CardAccount> cardAccounts = new ArrayList<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<Microloan> loans = new ArrayList<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<Complaints> complaints = new ArrayList<>();

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<Blog> blogs = new ArrayList<>();

    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
    private CreditScore creditScore;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<PartnerEntreprise> partnerEntreprises = new ArrayList<>();

    // ────────────────────────────────────────────────
    // TOUTES LES AUTRES RELATIONS SONT SUPPRIMÉES / COMMENTÉES
    // pour éviter les erreurs de mapping
    // ────────────────────────────────────────────────

    // @OneToMany(mappedBy = "user")
    // private List<Document> documents = new ArrayList<>();

    // @OneToMany(mappedBy = "project.user")
    // private List<Revenue> revenues = new ArrayList<>();

    // @OneToMany(mappedBy = "project.user")
    // private List<Expenses> expenses = new ArrayList<>();

    // @OneToMany(mappedBy = "project.user")
    // private List<FinancialSnapshot> financialSnapshots = new ArrayList<>();

    // @OneToMany(mappedBy = "project.user")
    // private List<RiskAssessment> riskAssessments = new ArrayList<>();

    // ────────────────────────────────────────────────
    // Méthodes helpers utiles (optionnelles mais recommandées)
    // ────────────────────────────────────────────────

    public void addCardAccount(CardAccount cardAccount) {
        cardAccounts.add(cardAccount);
        cardAccount.setUser(this);
    }

    public void removeCardAccount(CardAccount cardAccount) {
        cardAccounts.remove(cardAccount);
        cardAccount.setUser(null);
    }

    // Tu peux ajouter les mêmes helpers pour complaints, blogs, etc. si tu veux
}