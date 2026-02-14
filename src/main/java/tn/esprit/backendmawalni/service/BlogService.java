package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Blog;
import tn.esprit.backendmawalni.repository.BlogRepository;

import java.util.List;

@Service
public class BlogService {

    private final BlogRepository blogRepository;

    public BlogService(BlogRepository blogRepository) {
        this.blogRepository = blogRepository;
    }

    // GET ALL
    public List<Blog> getAllBlogs() {
        return blogRepository.findAll();
    }

    // GET BY ID
    public Blog getBlogById(Long id) {
        return blogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Blog not found with id " + id));
    }

    // CREATE
    public Blog createBlog(Blog blog) {
        return blogRepository.save(blog);
    }

    // UPDATE
    /*
    public Blog updateBlog(Long id, Blog blogDetails) {
        Blog blog = getBlogById(id);
        blog.setBlogTitle(blogDetails.getBlogTitle());
        blog.setBlogContent(blogDetails.getBlogContent());
        blog.setBlogPhoto(blogDetails.getBlogPhoto());
        return blogRepository.save(blog);
    }*/

    // DELETE
    public void deleteBlog(Long id) {
        blogRepository.deleteById(id);
    }

    // LIKE un blog
    /*/public Blog likeBlog(Long id) {
        Blog blog = getBlogById(id);
        blog.setLikes(blog.getLikes() + 1);
        return blogRepository.save(blog);
    }*/
}
