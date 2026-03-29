package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.entities.User;

import java.util.List;

public interface InsuranceRepository extends JpaRepository<Insurance, Long> {
    List<Insurance> findByUser(User user);

    // Par statut
    List<Insurance> findByStatus(String status);
}
