package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.CommentDTO;
import tn.esprit.backendmawalni.dto.CommentRequest;
import tn.esprit.backendmawalni.dto.SuggestionResponse;
import tn.esprit.backendmawalni.entities.Blog;
import tn.esprit.backendmawalni.entities.Comments;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.BlogRepository;
import tn.esprit.backendmawalni.repository.CommentsRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.CommentsService;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentsController {

    private final CommentsService commentsService;
    private final UserRepository userRepository;
    private final BlogRepository blogRepository;
    private final CommentsRepository commentsRepository;

    @GetMapping
    public ResponseEntity<List<CommentDTO>> getAllComments() {
        return ResponseEntity.ok(commentsService.getAllComments().stream()
                .map(CommentDTO::from).collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommentDTO> getComment(@PathVariable Long id) {
        return ResponseEntity.ok(CommentDTO.from(commentsService.getCommentById(id)));
    }

    @GetMapping("/blog/{blogId}")
    public ResponseEntity<List<CommentDTO>> getCommentsByBlog(@PathVariable Long blogId) {
        return ResponseEntity.ok(commentsService.getCommentsByBlogId(blogId).stream()
                .map(CommentDTO::from).collect(Collectors.toList()));
    }

    @PostMapping
    public ResponseEntity<CommentDTO> addComment(
            @RequestBody CommentRequest req,
            @AuthenticationPrincipal UserDetails userDetails) {

        Comments comment = new Comments();
        comment.setContent(req.getContent());
        comment.setSentimentScore(req.getSentimentScore());

        // Résoudre le blog
        if (req.getBlog() != null && req.getBlog().getBlogId() != null) {
            Blog blog = blogRepository.findById(req.getBlog().getBlogId()).orElse(null);
            comment.setBlog(blog);
        }

        // Résoudre le parent (reply)
        if (req.getParent() != null && req.getParent().getCommentId() != null) {
            Comments parent = commentsRepository.findById(req.getParent().getCommentId()).orElse(null);
            comment.setParent(parent);
        }

        // Résoudre l'utilisateur connecté
        if (userDetails != null) {
            User user = userRepository.findByEmail(userDetails.getUsername()).orElse(null);
            comment.setUser(user);
        }

        Comments created = commentsService.createComment(comment);
        return new ResponseEntity<>(CommentDTO.from(created), HttpStatus.CREATED);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "Contenu inapproprié") String reason) {
        commentsService.deleteCommentWithNotification(id, reason);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<CommentDTO> updateComment(@PathVariable Long id, @RequestBody CommentRequest req) {
        Comments existing = commentsService.getCommentById(id);
        existing.setContent(req.getContent());
        existing.setSentimentScore(req.getSentimentScore());
        Comments updated = commentsService.updateComment(id, existing);
        return ResponseEntity.ok(CommentDTO.from(updated));
    }

    @GetMapping("/suggest")
    public ResponseEntity<List<SuggestionResponse>> suggest(
            @RequestParam String text,
            @RequestParam(defaultValue = "3") int topK) {
        return ResponseEntity.ok(commentsService.getSimilarComments(text, topK));
    }
}