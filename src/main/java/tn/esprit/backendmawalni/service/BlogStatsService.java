package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.BlogStatsDTO;
import tn.esprit.backendmawalni.entities.Blog;
import tn.esprit.backendmawalni.entities.Comments;
import tn.esprit.backendmawalni.repository.BlogRepository;
import tn.esprit.backendmawalni.repository.CommentsRepository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BlogStatsService {

    private final BlogRepository     blogRepo;
    private final CommentsRepository commentsRepo;

    public BlogStatsDTO getStats() {

        List<Blog>     allBlogs    = blogRepo.findAll();
        List<Comments> allComments = commentsRepo.findAll();

        long totalBlogs    = allBlogs.size();
        long totalComments = allComments.size();
        long totalLikes    = allBlogs.stream().mapToLong(b -> b.getLikes()    != null ? b.getLikes()    : 0).sum();
        long totalDislikes = allBlogs.stream().mapToLong(b -> b.getDislikes() != null ? b.getDislikes() : 0).sum();

        double avgCommentsPerBlog = totalBlogs == 0 ? 0 :
                Math.round((double) totalComments / totalBlogs * 10.0) / 10.0;

        double avgSentimentScore = allComments.stream()
                .filter(c -> c.getSentimentScore() != null)
                .mapToInt(Comments::getSentimentScore)
                .average().orElse(0);
        avgSentimentScore = Math.round(avgSentimentScore * 10.0) / 10.0;

        // ── Top blogs by likes ────────────────────────────────────────────────
        List<BlogStatsDTO.BlogRankDTO> topByLikes = allBlogs.stream()
                .sorted(Comparator.comparingLong(b -> -(b.getLikes() != null ? b.getLikes() : 0)))
                .limit(5)
                .map(b -> BlogStatsDTO.BlogRankDTO.builder()
                        .title(truncate(b.getBlogTitle(), 30))
                        .value(b.getLikes() != null ? b.getLikes() : 0)
                        .build())
                .collect(Collectors.toList());

        // ── Top blogs by comments ─────────────────────────────────────────────
        Map<Long, Long> commentCountByBlog = allComments.stream()
                .filter(c -> c.getBlog() != null)
                .collect(Collectors.groupingBy(c -> c.getBlog().getBlogId(), Collectors.counting()));

        List<BlogStatsDTO.BlogRankDTO> topByComments = allBlogs.stream()
                .sorted(Comparator.comparingLong(b -> -commentCountByBlog.getOrDefault(b.getBlogId(), 0L)))
                .limit(5)
                .map(b -> BlogStatsDTO.BlogRankDTO.builder()
                        .title(truncate(b.getBlogTitle(), 30))
                        .value(commentCountByBlog.getOrDefault(b.getBlogId(), 0L))
                        .build())
                .collect(Collectors.toList());

        // ── Comments per month (last 12) ──────────────────────────────────────
        LocalDate now = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy");
        List<String> monthLabels      = new ArrayList<>();
        List<Long>   commentsPerMonth = new ArrayList<>();
        List<Long>   blogsPerMonth    = new ArrayList<>();

        for (int i = 11; i >= 0; i--) {
            LocalDate month = now.minusMonths(i);
            monthLabels.add(month.format(fmt));
            int y = month.getYear(), m = month.getMonthValue();

            commentsPerMonth.add(allComments.stream()
                    .filter(c -> c.getCreatedDate() != null
                            && c.getCreatedDate().getYear() == y
                            && c.getCreatedDate().getMonthValue() == m)
                    .count());

            blogsPerMonth.add(allBlogs.stream()
                    .filter(b -> b.getCreationDate() != null
                            && b.getCreationDate().getYear() == y
                            && b.getCreationDate().getMonthValue() == m)
                    .count());
        }

        // ── Sentiment distribution ────────────────────────────────────────────
        Map<String, Long> sentimentDistribution = new LinkedHashMap<>();
        for (int s = 1; s <= 5; s++) {
            final int score = s;
            sentimentDistribution.put(s + "★",
                    allComments.stream().filter(c -> c.getSentimentScore() != null && c.getSentimentScore() == score).count());
        }

        // ── Comments & likes per blog (top 10) ────────────────────────────────
        List<Blog> top10 = allBlogs.stream()
                .sorted(Comparator.comparingLong(b -> -commentCountByBlog.getOrDefault(b.getBlogId(), 0L)))
                .limit(10)
                .collect(Collectors.toList());

        List<String> blogTitles    = top10.stream().map(b -> truncate(b.getBlogTitle(), 25)).collect(Collectors.toList());
        List<Long>   commentCounts = top10.stream().map(b -> commentCountByBlog.getOrDefault(b.getBlogId(), 0L)).collect(Collectors.toList());
        List<Long>   likeCounts    = top10.stream().map(b -> b.getLikes()    != null ? (long) b.getLikes()    : 0L).collect(Collectors.toList());
        List<Long>   dislikeCounts = top10.stream().map(b -> b.getDislikes() != null ? (long) b.getDislikes() : 0L).collect(Collectors.toList());

        return BlogStatsDTO.builder()
                .totalBlogs(totalBlogs)
                .totalComments(totalComments)
                .totalLikes(totalLikes)
                .totalDislikes(totalDislikes)
                .avgCommentsPerBlog(avgCommentsPerBlog)
                .avgSentimentScore(avgSentimentScore)
                .topBlogsByLikes(topByLikes)
                .topBlogsByComments(topByComments)
                .monthLabels(monthLabels)
                .commentsPerMonth(commentsPerMonth)
                .blogsPerMonth(blogsPerMonth)
                .sentimentDistribution(sentimentDistribution)
                .blogTitles(blogTitles)
                .commentCounts(commentCounts)
                .likeCounts(likeCounts)
                .dislikeCounts(dislikeCounts)
                .build();
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}
