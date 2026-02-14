package tn.esprit.backendmawalni.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Insurance;

public interface InsuranceRepository extends JpaRepository<Insurance, Long> {
}
