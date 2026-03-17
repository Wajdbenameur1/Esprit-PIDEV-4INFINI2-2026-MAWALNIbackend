package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Data
public class Blog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long blogId;

    private String blogTitle;

    @Column(length = 5000)
    private String blogContent;

    private String blogPhoto;

    private LocalDateTime creationDate;

    private Integer likes = 0;

    @OneToMany(mappedBy = "blog", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Comments> comments;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
}
