package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
public class Comments {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long commentId;

    private String comment;
    private LocalDateTime commentDate;

    @ManyToOne
    @JoinColumn(name = "blog_id")
    private Blog blog;
}

