package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.client.MlSuggestionClient;
import tn.esprit.backendmawalni.dto.SuggestionResponse;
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
    private final EmailService emailService;
    private final MlSuggestionClient mlSuggestionClient;

    public CommentsService(CommentsRepository commentsRepository,
                           FinancialInsightRepository financialInsightRepository,
                           EmailService emailService,
                           MlSuggestionClient mlSuggestionClient) {
        this.commentsRepository = commentsRepository;
        this.financialInsightRepository = financialInsightRepository;
        this.emailService = emailService;
        this.mlSuggestionClient = mlSuggestionClient;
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
        comment.setFinancialInsight(savedInsight);
        return commentsRepository.save(comment);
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

    public void deleteCommentWithNotification(Long id, String reason) {
        Comments comment = getCommentById(id);

        String userEmail = comment.getUser() != null ? comment.getUser().getEmail() : null;
        String userName  = comment.getUser() != null ? comment.getUser().getName() : "Client";
        String blogTitle = comment.getBlog() != null ? comment.getBlog().getBlogTitle() : "un blog";

        commentsRepository.deleteById(id);

        if (userEmail != null) {
            emailService.sendCommentDeletedEmail(userEmail, userName, blogTitle, reason);
        }
    }

    public List<Comments> getCommentsByBlogId(Long blogId) {
        return commentsRepository.findByBlog_BlogId(blogId);
    }

    // ── NOUVEAU : suggestions ML ──────────────────────────────
    public List<SuggestionResponse> getSimilarComments(String text, int topK) {
        if (text == null || text.isBlank()) return List.of();
        return mlSuggestionClient.getSuggestions(text.trim(), topK);
    }
}
