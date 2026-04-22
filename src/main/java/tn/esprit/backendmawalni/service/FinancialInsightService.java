package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.FinancialInsight;
import tn.esprit.backendmawalni.repository.FinancialInsightRepository;

import java.time.LocalDateTime;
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

    public FinancialInsight createInsight(FinancialInsight insight) {

        // 🔹 Obligatoire
        if (insight.getIndicatorType() == null)
            throw new RuntimeException("IndicatorType est obligatoire et doit être une valeur valide (FPI, RSI, CREDIT_SCORE, LIQUIDITY_INDEX)");

        if (insight.getRelatedTopic() == null)
            throw new RuntimeException("RelatedTopic est obligatoire et doit être une valeur valide (REPAYMENT, CREDIT, INTEREST, RISK)");

        if (insight.getValue() < 0)
            throw new RuntimeException("Value doit être positive");

        insight.setGeneratedDate(LocalDateTime.now());

        return financialInsightRepository.save(insight);
    }

    // UPDATE
    // UPDATE avec contrôle de saisie
    public FinancialInsight updateInsight(Long id, FinancialInsight insightDetails) {

        FinancialInsight insight = getInsightById(id);

        // ✅ Contrôle avant mise à jour
        if (insightDetails.getIndicatorType() == null)
            throw new RuntimeException("IndicatorType est obligatoire et doit être valide");

        if (insightDetails.getRelatedTopic() == null)
            throw new RuntimeException("RelatedTopic est obligatoire et doit être valide");

        if (insightDetails.getValue() < 0)
            throw new RuntimeException("Value doit être positive");

        // ✅ Mettre à jour les champs
        insight.setIndicatorType(insightDetails.getIndicatorType());
        insight.setValue(insightDetails.getValue());
        insight.setRelatedTopic(insightDetails.getRelatedTopic());

        // ✅ Mettre la date automatiquement à l'heure actuelle
        insight.setGeneratedDate(LocalDateTime.now());

        return financialInsightRepository.save(insight);
    }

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

    public List<FinancialInsight> getInsightsByBlog(Long blogId) {
        return financialInsightRepository.findByBlogId(blogId);
    }

}
