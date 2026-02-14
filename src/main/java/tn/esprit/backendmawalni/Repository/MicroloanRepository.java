package tn.esprit.backendmawalni.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Microloan;

public interface MicroloanRepository extends JpaRepository<Microloan, Long> {
}
