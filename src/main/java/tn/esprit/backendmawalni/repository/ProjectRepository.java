package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {
}
