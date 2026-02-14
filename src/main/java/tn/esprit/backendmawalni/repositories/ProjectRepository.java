package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {
}
