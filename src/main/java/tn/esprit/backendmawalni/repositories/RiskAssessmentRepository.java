package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.RiskAssessment;
import tn.esprit.backendmawalni.entities.Project;

import java.util.List;

public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, Long> {
    List<RiskAssessment> findByProject(Project project);
}
