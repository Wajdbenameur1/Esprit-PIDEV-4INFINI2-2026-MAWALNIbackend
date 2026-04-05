package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.backendmawalni.entities.enums.IndicatorType;
import tn.esprit.backendmawalni.entities.enums.RelatedTopic;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties({"comment", "hibernateLazyInitializer", "handler"})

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

    @OneToOne(mappedBy = "financialInsight", fetch = FetchType.LAZY)
    @JsonIgnore
    private Comments comment;



}
