package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.ProjectStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

@Getter
@Setter
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long projectId;

    private String projectName;

    @Enumerated(EnumType.STRING)
    private ProjectStatus status;

    private Double calculatedMaxAmount;

    private LocalDate requestDate;
    private LocalDate decisionDate;
    private Boolean clientConfirmation;
    private String adminComment;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @ElementCollection
    @CollectionTable(name = "project_field_values", joinColumns = @JoinColumn(name = "project_id"))
    @MapKeyColumn(name = "field_key")
    @Column(name = "field_value")
    private Map<String, String> dynamicFields;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "credit_pack_id")
    private CreditPack creditPack;


    @OneToMany(mappedBy = "project")
    private List<Microloan>microloans;
  }

