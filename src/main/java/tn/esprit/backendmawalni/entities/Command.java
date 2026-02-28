package tn.esprit.backendmawalni.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.backendmawalni.entities.enums.CommandStatus;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Command {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long commandId;

    private String amount;

    @Enumerated(EnumType.STRING)
    private CommandStatus status;

    private LocalDateTime createdAt;

    // On ne sérialise que l'userId pour éviter les boucles infinies
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties({"partnerEntreprises", "password", "salary",
            "cardAccounts", "loans", "complaints", "blogs", "creditScore",
            "hibernateLazyInitializer", "handler"})
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    @JsonIgnoreProperties({"partnerEntreprise", "hibernateLazyInitializer", "handler"})
    private Service service;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = CommandStatus.PENDING;
        }
    }
}