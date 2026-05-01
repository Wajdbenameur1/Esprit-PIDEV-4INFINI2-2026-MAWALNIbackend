package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Comments;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.CommentsService;
import tn.esprit.backendmawalni.dto.SuggestionResponse;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentsController {

    private final CommentsService commentsService;  // ✅ final
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<List<Comments>> getAllComments() {
        return ResponseEntity.ok(commentsService.getAllComments());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Comments> getComment(@PathVariable Long id) {
        return ResponseEntity.ok(commentsService.getCommentById(id));
    }
    @GetMapping("/blog/{blogId}")
    public ResponseEntity<List<Comments>> getCommentsByBlog(@PathVariable Long blogId) {
        return ResponseEntity.ok(commentsService.getCommentsByBlogId(blogId));
    }
    @PostMapping
    public ResponseEntity<Comments> addComment(
            @RequestBody Comments comment,
            @AuthenticationPrincipal UserDetails userDetails) {

        if (userDetails != null) {
            User user = userRepository.findByEmail(userDetails.getUsername()).orElse(null);
            comment.setUser(user);
        }

        Comments created = commentsService.createComment(comment);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "Contenu inapproprié") String reason) {
        commentsService.deleteCommentWithNotification(id, reason);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Comments> updateComment(@PathVariable Long id, @RequestBody Comments comment) {
        Comments updated = commentsService.updateComment(id, comment);
        return ResponseEntity.ok(updated);
    }


    @GetMapping("/suggest")
    public ResponseEntity<List<SuggestionResponse>> suggest(
            @RequestParam String text,
            @RequestParam(defaultValue = "3") int topK) {
        return ResponseEntity.ok(commentsService.getSimilarComments(text, topK));
    }


}