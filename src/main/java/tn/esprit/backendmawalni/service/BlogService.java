package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Blog;
import tn.esprit.backendmawalni.repository.BlogRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BlogService {

    private final BlogRepository blogRepository;

    public BlogService(BlogRepository blogrepository) {
        this.blogRepository = blogrepository;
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
    // CREATE avec contrôle de saisie
    public Blog createBlog(Blog blog) {

        // Vérifier que le titre n'est pas vide et a au moins 5 caractères
        if (blog.getBlogTitle() == null || blog.getBlogTitle().trim().length() < 5) {
            throw new RuntimeException("Le titre doit contenir au moins 5 caractères");
        }

        // Vérifier que le contenu n'est pas vide et a au moins 5 caractères
        if (blog.getBlogContent() == null || blog.getBlogContent().trim().length() < 5) {
            throw new RuntimeException("Le contenu doit contenir au moins 5 caractères");
        }

        // Vérifier que la photo n'est pas vide
        if (blog.getBlogPhoto() == null || blog.getBlogPhoto().trim().isEmpty()) {
            throw new RuntimeException("La photo du blog est obligatoire");
        }

        // Vérifier que le nombre de likes n'est pas négatif
        if (blog.getLikes() != null && blog.getLikes() < 0) {
            throw new RuntimeException("Le nombre de likes ne peut pas être négatif");
        }

        // Initialiser la date de création si elle est null
        if (blog.getCreationDate() == null) {
            blog.setCreationDate(LocalDateTime.now());
        }

        return blogRepository.save(blog);
    }

    // UPDATE
    public Blog updateBlog(Long id, Blog blogDetails) {
        Blog blog = getBlogById(id);
        blog.setBlogTitle(blogDetails.getBlogTitle());
        blog.setBlogContent(blogDetails.getBlogContent());
        blog.setBlogPhoto(blogDetails.getBlogPhoto());
        return blogRepository.save(blog);
    }

    // LIKE
    public Blog likeBlog(Long id) {
        Blog blog = getBlogById(id);
        blog.setLikes(blog.getLikes() + 1);
        return blogRepository.save(blog);
    }

    public Blog dislikeBlog(Long id) {
        Blog blog = getBlogById(id);
        blog.setDislikes((blog.getDislikes() == null ? 0 : blog.getDislikes()) + 1);
        return blogRepository.save(blog);
    }



    public void deleteBlog(Long id) {
        blogRepository.deleteById(id);
    }


}
