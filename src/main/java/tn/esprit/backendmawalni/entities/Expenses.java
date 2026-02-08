package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class Expenses {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long expenseId;

    private String description;
    private Double amount;
    private String activity;

    @ManyToOne
    @JoinColumn(name = "project_id")
    private Project project;
}

