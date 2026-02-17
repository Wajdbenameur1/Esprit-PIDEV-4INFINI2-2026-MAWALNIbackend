package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.CreditPack;

public interface CreditPackRepository extends JpaRepository<CreditPack, Long> {
    // Méthodes custom si besoin
}
