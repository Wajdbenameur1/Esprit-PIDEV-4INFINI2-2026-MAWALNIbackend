package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.FinancialInsight;
import tn.esprit.backendmawalni.repository.FinancialInsightRepository;

import java.util.List;

@Service
public class FinancialInsightService {

    private final FinancialInsightRepository financialInsightRepository;

    public FinancialInsightService(FinancialInsightRepository financialInsightRepository) {
        this.financialInsightRepository = financialInsightRepository;
    }

    // GET ALL
    public List<FinancialInsight> getAllInsights() {
        return financialInsightRepository.findAll();
    }

    // GET BY ID
    public FinancialInsight getInsightById(Long id) {
        return financialInsightRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Financial Insight not found with id " + id));
    }

    // CREATE
    public FinancialInsight createInsight(FinancialInsight insight) {
        return financialInsightRepository.save(insight);
    }

    // UPDATE
    /*public FinancialInsight updateInsight(Long id, FinancialInsight insightDetails) {
        FinancialInsight insight = getInsightById(id);
        insight.setIndicatorType(insightDetails.getIndicatorType());
        insight.setValue(insightDetails.getValue());
        insight.setRelatedTopic(insightDetails.getRelatedTopic());
        return financialInsightRepository.save(insight);
    }*/

    // DELETE
    public void deleteInsight(Long id) {
        financialInsightRepository.deleteById(id);
    }

    // GET Insight by Comment ID
    public FinancialInsight getInsightByComment(Long commentId) {
        FinancialInsight insight = financialInsightRepository.findByComment_CommentId(commentId);
        if (insight == null) {
            throw new RuntimeException("Financial Insight not found for comment id " + commentId);
        }
        return insight;
    }
}
