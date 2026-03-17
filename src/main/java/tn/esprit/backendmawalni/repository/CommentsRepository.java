package tn.esprit.backendmawalni.repository;

import tn.esprit.backendmawalni.entities.Comments;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentsRepository extends JpaRepository<Comments, Long> {
    List<Comments> findByBlog_BlogId(Long blogId);
    List<Comments> findByUser_UserId(Long userId);
}
