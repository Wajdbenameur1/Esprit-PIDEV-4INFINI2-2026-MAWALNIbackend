package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Comments;
import tn.esprit.backendmawalni.repository.CommentsRepository;

import java.util.List;

@Service
public class CommentsService {

    private final CommentsRepository commentsRepository;

    public CommentsService(CommentsRepository commentsRepository) {
        this.commentsRepository = commentsRepository;
    }

    // GET ALL
    public List<Comments> getAllComments() {
        return commentsRepository.findAll();
    }

    // GET BY ID
    public Comments getCommentById(Long id) {
        return commentsRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Comment not found with id " + id));
    }

    // CREATE
    public Comments createComment(Comments comment) {
        return commentsRepository.save(comment);
    }

    // UPDATE
    /*public Comments updateComment(Long id, Comments commentDetails) {
        Comments comment = getCommentById(id);
        comment.setContent(commentDetails.getContent());
        comment.setSentimentScore(commentDetails.getSentimentScore());
        return commentsRepository.save(comment);
    }
*/
    // DELETE
    public void deleteComment(Long id) {
        commentsRepository.deleteById(id);
    }

    // GET comments by Blog ID
    public List<Comments> getCommentsByBlogId(Long blogId) {
        return commentsRepository.findByBlog_BlogId(blogId);
    }
}
