package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Blog;
import tn.esprit.backendmawalni.service.BlogService;

import java.util.List;

@RestController
@RequestMapping("/api/blogs")
@RequiredArgsConstructor

public class BlogController {

    private  BlogService blogService;

    // GET ALL
    @GetMapping
    public ResponseEntity<List<Blog>> getAllBlogs() {
        return ResponseEntity.ok(blogService.getAllBlogs());
    }

    // GET ONE
    @GetMapping("/{id}")
    public ResponseEntity<Blog> getBlog(@PathVariable Long id) {
        return ResponseEntity.ok(blogService.getBlogById(id));
    }

    // CREATE / ADD
    @PostMapping
    public ResponseEntity<Blog> addBlog(@RequestBody Blog blog) {
        Blog created = blogService.createBlog(blog);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // UPDATE
    /*@PutMapping("/{id}")
    public ResponseEntity<Blog> updateBlog(@PathVariable Long id, @RequestBody Blog blog) {
        //Blog updated = blogService.updateBlog(id, blog);
        //return ResponseEntity.ok(updated);
    }*/

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBlog(@PathVariable Long id) {
        blogService.deleteBlog(id);
        return ResponseEntity.noContent().build();
    }

    // LIKE un blog
    /*@PostMapping("/{id}/like")
    public ResponseEntity<Blog> likeBlog(@PathVariable Long id) {
        //Blog liked = blogService.likeBlog(id);
        //return ResponseEntity.ok(liked);
    }*/
}
