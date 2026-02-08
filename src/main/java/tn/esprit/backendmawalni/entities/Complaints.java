package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.Data;
import tn.esprit.backendmawalni.entities.enums.ComplaintStatus;

import java.time.LocalDateTime;

@Entity
@Data
public class Complaints {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long complaintId;

    private String content;
    private LocalDateTime complaintDate;

    @Enumerated(EnumType.STRING)
    private ComplaintStatus status;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;
}

