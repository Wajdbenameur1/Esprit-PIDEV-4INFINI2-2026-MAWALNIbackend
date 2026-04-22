package tn.esprit.backendmawalni.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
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
    private final JavaMailSender mailSender;

    public CommentsService(CommentsRepository commentsRepository,
                           FinancialInsightRepository financialInsightRepository,
                           JavaMailSender mailSender) {
        this.commentsRepository = commentsRepository;
        this.financialInsightRepository = financialInsightRepository;
        this.mailSender = mailSender;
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

        System.out.println(">>> USER: " + comment.getUser());
        System.out.println(">>> EMAIL: " + (comment.getUser() != null ? comment.getUser().getEmail() : "NULL"));
        System.out.println(">>> BLOG: " + (comment.getBlog() != null ? comment.getBlog().getBlogTitle() : "NULL"));

        String userEmail = comment.getUser() != null ? comment.getUser().getEmail() : null;
        String userName = comment.getUser() != null ? comment.getUser().getName() : "Client";
        String blogTitle = comment.getBlog() != null ? comment.getBlog().getBlogTitle() : "un blog";

        commentsRepository.deleteById(id);

        if (userEmail != null) {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                helper.setTo(userEmail);
                helper.setSubject("Votre commentaire a été supprimé - MAWALNI");
                String html = """
                <body style="font-family:Arial,sans-serif;background:#f4f6f9;padding:40px;">
                  <div style="max-width:600px;margin:auto;background:#fff;border-radius:12px;overflow:hidden;">
                    <div style="background:linear-gradient(135deg,#f5365c,#f56036);padding:30px;text-align:center;">
                      <h1 style="color:#fff;margin:0;">Mawalni</h1>
                    </div>
                    <div style="padding:40px;">
                      <h2 style="color:#2d3748;">Bonjour, %s!</h2>
                      <p style="color:#718096;">Votre commentaire sur le blog <strong>"%s"</strong> a été supprimé.</p>
                      <div style="background:#fff5f5;border-left:4px solid #fc8181;padding:14px;border-radius:6px;">
                        <strong style="color:#c53030;">Raison : %s</strong>
                      </div>
                      <p style="color:#718096;margin-top:20px;">Merci de respecter les règles de la communauté MAWALNI.</p>
                    </div>
                  </div>
                </body>
            """.formatted(userName, blogTitle, reason);
                helper.setText(html, true);
                mailSender.send(message);
                System.out.println(">>> EMAIL ENVOYÉ à " + userEmail);
            } catch (MessagingException e) {
                System.err.println(">>> ERREUR EMAIL: " + e.getMessage());
            }
        } else {
            System.out.println(">>> EMAIL NON ENVOYÉ - userEmail est NULL");
        }
    }

    public List<Comments> getCommentsByBlogId(Long blogId) {
        return commentsRepository.findByBlog_BlogId(blogId);
    }
}
