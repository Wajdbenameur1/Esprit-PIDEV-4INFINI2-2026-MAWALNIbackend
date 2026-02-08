package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Data
public class Blog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long blogId;

    private String blogPhoto;
    private LocalDateTime creationDate;
    private Integer likes;

    @OneToMany(mappedBy = "blog")
    private List<Comments> comments;
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
}

