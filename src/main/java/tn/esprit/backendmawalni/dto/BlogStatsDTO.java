package tn.esprit.backendmawalni.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class BlogStatsDTO {

    // ── KPIs ──────────────────────────────────────────────────────────────────
    private long totalBlogs;
    private long totalComments;
    private long totalLikes;
    private long totalDislikes;
    private double avgCommentsPerBlog;
    private double avgSentimentScore;

    // ── Top blogs by likes ────────────────────────────────────────────────────
    private List<BlogRankDTO> topBlogsByLikes;

    // ── Top blogs by comments ─────────────────────────────────────────────────
    private List<BlogRankDTO> topBlogsByComments;

    // ── Comments per month (last 12) ──────────────────────────────────────────
    private List<String> monthLabels;
    private List<Long>   commentsPerMonth;
    private List<Long>   blogsPerMonth;

    // ── Sentiment distribution ────────────────────────────────────────────────
    private Map<String, Long> sentimentDistribution; // "1★" → count

    // ── Comments per blog (top 10) ────────────────────────────────────────────
    private List<String> blogTitles;
    private List<Long>   commentCounts;

    // ── Likes vs Dislikes per blog (top 10) ───────────────────────────────────
    private List<Long> likeCounts;
    private List<Long> dislikeCounts;

    @Data
    @Builder
    public static class BlogRankDTO {
        private String title;
        private long   value;
    }
}
