package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Project;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByUser_UserId(Long userId);
}