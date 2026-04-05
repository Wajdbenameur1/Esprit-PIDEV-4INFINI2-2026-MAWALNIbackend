package tn.esprit.backendmawalni.repository;

import tn.esprit.backendmawalni.dto.FinancialInsightDTO;
import tn.esprit.backendmawalni.entities.FinancialInsight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FinancialInsightRepository extends JpaRepository<FinancialInsight, Long> {

    @Query("SELECT new tn.esprit.backendmawalni.dto.FinancialInsightDTO(f.insightId, f.indicatorType, f.value, f.relatedTopic, f.generatedDate) FROM FinancialInsight f")
    List<FinancialInsightDTO> findAllAsDTO();

    FinancialInsight findByComment_CommentId(Long commentId);

    @Query("SELECT f FROM FinancialInsight f JOIN Comments c ON f.insightId = c.financialInsight.insightId WHERE c.blog.blogId = :blogId")
    List<FinancialInsight> findByBlogId(@Param("blogId") Long blogId);
}
