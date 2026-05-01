package tn.esprit.backendmawalni.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.Blog;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BlogDTO {

    private Long blogId;
    private String blogTitle;
    private String blogContent;
    private String blogPhoto;
    private LocalDateTime creationDate;
    private Integer likes;
    private Integer dislikes;

    public static BlogDTO from(Blog blog) {
        BlogDTO dto = new BlogDTO();
        dto.setBlogId(blog.getBlogId());
        dto.setBlogTitle(blog.getBlogTitle());
        dto.setBlogContent(blog.getBlogContent());
        dto.setBlogPhoto(blog.getBlogPhoto());
        dto.setCreationDate(blog.getCreationDate());
        dto.setLikes(blog.getLikes());
        dto.setDislikes(blog.getDislikes());
        return dto;
    }
}
