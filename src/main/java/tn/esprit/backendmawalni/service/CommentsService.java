package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Comments;
import tn.esprit.backendmawalni.entities.FinancialInsight;
import tn.esprit.backendmawalni.entities.enums.IndicatorType;
import tn.esprit.backendmawalni.entities.enums.RelatedTopic;
import tn.esprit.backendmawalni.repository.CommentsRepository;
import tn.esprit.backendmawalni.repository.FinancialInsightRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CommentsService {

    private final CommentsRepository commentsRepository;
    private final FinancialInsightRepository financialInsightRepository;

    public CommentsService(CommentsRepository commentsRepository,
                           FinancialInsightRepository financialInsightRepository) {
        this.commentsRepository = commentsRepository;
        this.financialInsightRepository = financialInsightRepository;
    }

    public List<Comments> getAllComments() {
        return commentsRepository.findAll();
    }

    public Comments getCommentById(Long id) {
        return commentsRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Comment not found with id " + id));
    }

    public Comments createComment(Comments comment) {
        comment.setCreatedDate(LocalDateTime.now());

        // Génération automatique du FinancialInsight
        FinancialInsight insight = new FinancialInsight();
        insight.setGeneratedDate(LocalDateTime.now());

        String text = comment.getContent() != null ? comment.getContent().toLowerCase() : "";
        int score = comment.getSentimentScore() != null ? comment.getSentimentScore() : 3;

        if (text.contains("credit") || text.contains("crédit") || text.contains("score")) {
            insight.setRelatedTopic(RelatedTopic.CREDIT);
            insight.setIndicatorType(IndicatorType.CREDIT_SCORE);
            insight.setValue(score >= 4 ? 750.0 : score == 3 ? 550.0 : 350.0);
        } else if (text.contains("repay") || text.contains("remboursement") || text.contains("payment")) {
            insight.setRelatedTopic(RelatedTopic.REPAYMENT);
            insight.setIndicatorType(IndicatorType.LIQUIDITY_INDEX);
            insight.setValue(score >= 4 ? 1.5 : score == 3 ? 0.8 : 0.3);
        } else if (text.contains("interest") || text.contains("taux") || text.contains("intérêt")) {
            insight.setRelatedTopic(RelatedTopic.INTEREST);
            insight.setIndicatorType(IndicatorType.RSI);
            insight.setValue(score >= 4 ? 70.0 : score == 3 ? 45.0 : 25.0);
        } else {
            insight.setRelatedTopic(RelatedTopic.RISK);
            insight.setIndicatorType(IndicatorType.FPI);
            insight.setValue(score >= 4 ? 1.2 : score == 3 ? 0.6 : 0.2);
        }

        FinancialInsight savedInsight = financialInsightRepository.save(insight);
        comment.setFinancialInsight(savedInsight);  // ← lier AVANT le premier save
        return commentsRepository.save(comment);    // ← un seul save
    }


    public Comments updateComment(Long id, Comments commentDetails) {
        Comments comment = getCommentById(id);
        comment.setContent(commentDetails.getContent());
        comment.setSentimentScore(commentDetails.getSentimentScore());
        comment.setBlog(commentDetails.getBlog());
        comment.setUser(commentDetails.getUser());
        comment.setFinancialInsight(commentDetails.getFinancialInsight());
        return commentsRepository.save(comment);
    }

    public void deleteComment(Long id) {
        commentsRepository.deleteById(id);
    }

    public List<Comments> getCommentsByBlogId(Long blogId) {
        return commentsRepository.findByBlog_BlogId(blogId);
    }
}
