package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.InsuranceStatus;

import java.time.LocalDate;
@Setter
@Getter
@Entity
@Data

public class Insurance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long insuranceId;

    private String type;
    private Double coverageAmount;
    private Double premium;
    private LocalDate startDate;
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    private InsuranceStatus status;
    @OneToOne(mappedBy = "insurance")
    private Microloan microloan;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

}

