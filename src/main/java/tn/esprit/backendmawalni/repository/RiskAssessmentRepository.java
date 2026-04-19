package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.RiskAssessment;
import tn.esprit.backendmawalni.entities.Project;

import java.util.List;
import java.util.Optional;

public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, Long> {
    List<RiskAssessment> findByProject(Project project);
    void deleteByProject_ProjectId(Long projectId);
    Optional<RiskAssessment> findByProject_ProjectId(Long projectId);
}
