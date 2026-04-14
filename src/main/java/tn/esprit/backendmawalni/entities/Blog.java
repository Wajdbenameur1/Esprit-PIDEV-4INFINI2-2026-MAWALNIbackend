package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class Blog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long blogId;

    private String blogTitle;

    @Column(length = 5000)
    private String blogContent;

    @Column(columnDefinition = "LONGTEXT")
    private String blogPhoto;


    private LocalDateTime creationDate;

    private Integer likes = 0;
    private Integer dislikes = 0;


    @OneToMany(mappedBy = "blog", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnoreProperties({"blog"})
    private List<Comments> comments;


    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonIgnore  // ← ajoute ça

    private User user;
}
