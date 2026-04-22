package tn.esprit.backendmawalni.dto;

import lombok.Getter;
import tn.esprit.backendmawalni.entities.enums.IndicatorType;
import tn.esprit.backendmawalni.entities.enums.RelatedTopic;
import java.time.LocalDateTime;

@Getter
public class FinancialInsightDTO {
    public Long insightId;
    public String indicatorType;
    public Double value;
    public String relatedTopic;
    public LocalDateTime generatedDate;

    public FinancialInsightDTO(Long insightId, IndicatorType indicatorType, Double value, RelatedTopic relatedTopic, LocalDateTime generatedDate) {
        this.insightId = insightId;
        this.indicatorType = indicatorType != null ? indicatorType.name() : null;
        this.value = value;
        this.relatedTopic = relatedTopic != null ? relatedTopic.name() : null;
        this.generatedDate = generatedDate;
    }
}
