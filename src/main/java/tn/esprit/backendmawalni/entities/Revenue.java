package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class Revenue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long revenueId;

    private String description;
    private Double amount;
    private String activity;

    @ManyToOne
    private Project project;
}

