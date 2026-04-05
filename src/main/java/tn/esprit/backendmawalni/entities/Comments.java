package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor


public class Comments {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long commentId;


    @Column(length = 2000)
    private String content;

    private LocalDateTime createdDate;

    private Integer sentimentScore;

    @ManyToOne
    @JoinColumn(name = "blog_id")
    @JsonIgnoreProperties({"comments", "user"})
    private Blog blog;

    @ManyToOne
    @JoinColumn(name = "user_id")
    @JsonIgnoreProperties({"password", "comments", "microloans", "creditScore", "verificationToken", "resetPasswordToken", "blogs"})
    private User user;


    @ManyToOne
    @JoinColumn(name = "parent_id")
    @JsonIgnore
    private Comments parent;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL)
    @JsonIgnoreProperties({"parent", "replies"})
    private List<Comments> replies = new ArrayList<>();


    @OneToOne
    @JoinColumn(name = "financial_insight_id")
    @JsonIgnoreProperties({"comment"})
    private FinancialInsight financialInsight;


}

