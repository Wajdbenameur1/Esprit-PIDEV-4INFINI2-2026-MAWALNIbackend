package tn.esprit.backendmawalni.entities;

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
    private String password;
    private String address;
    private String numTelephone;
    private String photoUrl;
    private Role role;
    private Double salary;

    @OneToMany(mappedBy = "user")
    private List<Project> projects;

    @OneToMany(mappedBy = "user")
    private List<Microloan> loans;

    @OneToMany(mappedBy = "user")
    private List<Complaints> complaints;
    @OneToMany(mappedBy = "user")
    private List<SupplierCard> supplierCards;

    @OneToMany(mappedBy = "user")
    private List<Blog>blogs;
    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    private CreditScore creditScore;
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    private List<PartnerEntreprise> partnerEntreprises;



}

