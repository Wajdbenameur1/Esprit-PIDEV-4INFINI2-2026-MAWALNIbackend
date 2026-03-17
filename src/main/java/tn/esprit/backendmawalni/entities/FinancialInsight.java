package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.RelatedTopic;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class FinancialInsight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long insightId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IndicatorType indicatorType;

    private Double value;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RelatedTopic relatedTopic;

    private LocalDateTime generatedDate;

    @OneToOne(mappedBy = "financialInsight")
    @JsonIgnore // <-- ajoute ça
    private Comments comment;
}
