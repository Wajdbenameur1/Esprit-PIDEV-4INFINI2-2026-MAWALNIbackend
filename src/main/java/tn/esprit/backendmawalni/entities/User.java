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

    // ─── Relations gérées par les autres modules ───────────────────────────────

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<PartnerEntreprise> partnerEntreprises = new ArrayList<>();

    // ✅ Getters/Setters explicites pour éviter le bug Lombok sur "userId"
    public Long getUserId() {
        return this.userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
