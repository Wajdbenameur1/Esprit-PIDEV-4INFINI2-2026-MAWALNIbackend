package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Comments;
import tn.esprit.backendmawalni.service.CommentsService;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentsController {

    private final CommentsService commentsService;  // ✅ final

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
    public ResponseEntity<Comments> addComment(@RequestBody Comments comment) {
        Comments created = commentsService.createComment(comment);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteComment(@PathVariable Long id) {
        commentsService.deleteComment(id);
        return ResponseEntity.noContent().build();
    }
    @PutMapping("/{id}")
    public ResponseEntity<Comments> updateComment(@PathVariable Long id, @RequestBody Comments comment) {
        Comments updated = commentsService.updateComment(id, comment);
        return ResponseEntity.ok(updated);
    }


}