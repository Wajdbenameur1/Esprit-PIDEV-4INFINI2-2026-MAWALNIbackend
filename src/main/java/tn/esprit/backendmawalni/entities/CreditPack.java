package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Entity
@Getter
@Setter
public class CreditPack {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long packId;

    private String name;
    private String sector;
    private String description;
    private Double maxRatioOnSalary;

    @OneToMany(mappedBy = "creditPack")
    private List<Project> projects;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

}
