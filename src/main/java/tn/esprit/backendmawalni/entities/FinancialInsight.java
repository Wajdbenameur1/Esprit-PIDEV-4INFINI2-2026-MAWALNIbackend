package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.IndicatorType;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Data
public class FinancialInsight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long insightId;

    @Enumerated(EnumType.STRING)
    private IndicatorType indicatorType;

    private Double value;

    private String relatedTopic;

    private LocalDateTime generatedDate;

    @OneToOne(mappedBy = "financialInsight")
    private Comments comment;
}
