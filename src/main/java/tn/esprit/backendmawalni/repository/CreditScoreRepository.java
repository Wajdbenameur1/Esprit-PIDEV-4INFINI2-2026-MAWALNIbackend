package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.CreditScore;

import java.util.Optional;

public interface CreditScoreRepository extends JpaRepository<CreditScore, Long> {

    // Find credit score by user id (because relation is CreditScore.user.userId)
    Optional<CreditScore> findByUser_UserId(Long userId);

    // Check if a user already has a credit score (OneToOne constraint)
    boolean existsByUser_UserId(Long userId);
}
