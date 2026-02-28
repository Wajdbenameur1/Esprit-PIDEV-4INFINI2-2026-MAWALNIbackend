package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.enums.Role;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "user")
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

    // ✅ Getter explicite pour éviter le problème Lombok avec "userId"
    public Long getUserId() {
        return this.userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public void addCardAccount(CardAccount cardAccount) {
        cardAccounts.add(cardAccount);
        cardAccount.setUser(this);
    }

    public void removeCardAccount(CardAccount cardAccount) {
        cardAccounts.remove(cardAccount);
        cardAccount.setUser(null);
    }
}