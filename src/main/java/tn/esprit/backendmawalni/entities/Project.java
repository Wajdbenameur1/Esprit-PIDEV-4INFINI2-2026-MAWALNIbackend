package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long projectId;

    private String projectName;
    private String status;
    private Double calculatedMaxAmount;

    private LocalDateTime requestDate;
    private LocalDateTime decisionDate;
    private Boolean clientConfirmation;
    private String adminComment;

    @Column(updatable = false)
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Lob
    private String dynamicFields;

    @ManyToOne
    @JoinColumn(name = "credit_pack_id")
    private CreditPack creditPack;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

}
