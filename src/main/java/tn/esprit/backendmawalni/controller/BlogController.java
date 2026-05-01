package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.BlogDTO;
import tn.esprit.backendmawalni.entities.Blog;
import tn.esprit.backendmawalni.service.BlogService;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/blogs")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;

    @GetMapping
    public List<BlogDTO> getAllBlogs() {
        return blogService.getAllBlogs().stream()
                .map(BlogDTO::from)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BlogDTO> getBlog(@PathVariable Long id) {
        return ResponseEntity.ok(BlogDTO.from(blogService.getBlogById(id)));
    }

    @PostMapping
    public ResponseEntity<BlogDTO> addBlog(@RequestBody Blog blog) {
        Blog created = blogService.createBlog(blog);
        return new ResponseEntity<>(BlogDTO.from(created), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<BlogDTO> updateBlog(@PathVariable Long id, @RequestBody Blog blog) {
        Blog updated = blogService.updateBlog(id, blog);
        return ResponseEntity.ok(BlogDTO.from(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBlog(@PathVariable Long id) {
        blogService.deleteBlog(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/like")
    public ResponseEntity<BlogDTO> likeBlog(@PathVariable Long id) {
        return ResponseEntity.ok(BlogDTO.from(blogService.likeBlog(id)));
    }

    @PostMapping("/{id}/dislike")
    public ResponseEntity<BlogDTO> dislikeBlog(@PathVariable Long id) {
        return ResponseEntity.ok(BlogDTO.from(blogService.dislikeBlog(id)));
    }

}
