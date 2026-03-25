package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Microloan;

public interface MicroloanRepository extends JpaRepository<Microloan, Long> {
    void deleteByProject_ProjectId(Long projectId);
}
