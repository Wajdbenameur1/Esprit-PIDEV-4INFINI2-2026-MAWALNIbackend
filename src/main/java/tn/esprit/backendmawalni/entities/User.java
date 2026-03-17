package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.Role;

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
    private String email;
    private String password;
    private String address;
    private String numTelephone;
    private String photoUrl;
    private Role role;
    private Double salary;

    // Relations existantes
   // @OneToMany(mappedBy = "user")
 //   private List<Microloan> loans;

   // @OneToMany(mappedBy = "user")
   // private List<Complaints> complaints;

  //  @OneToMany(mappedBy = "user")
  //  private List<SupplierCard> supplierCards;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    private List<Blog> blogs;

  // private CreditScore creditScore;

   // @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
   // private List<PartnerEntreprise> partnerEntreprises;



}
