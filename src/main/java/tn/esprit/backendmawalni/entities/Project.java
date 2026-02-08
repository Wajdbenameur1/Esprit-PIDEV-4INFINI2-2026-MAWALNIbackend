package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;

import java.util.List;

@Entity
@Data
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long projectId;

    private String sector;
    private String address;
    private String patentPhoto;
    private String identification;
    private String rib;
    private String dossierComptable;

    @ManyToOne
    private User user;

    @OneToMany(mappedBy = "project")
    private List<Expenses> expenses;

    @OneToMany(mappedBy = "project")
    private List<Revenue> revenues;
    @OneToMany(mappedBy = "project")
    private List<RiskAssessment>riskAssessments;
    @OneToMany(mappedBy = "project")
    private List<Microloan>microloans;
}

