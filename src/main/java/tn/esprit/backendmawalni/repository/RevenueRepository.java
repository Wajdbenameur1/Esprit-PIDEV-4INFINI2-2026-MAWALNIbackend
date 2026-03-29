package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.Revenue;
import tn.esprit.backendmawalni.entities.Project;

import java.util.List;

public interface RevenueRepository extends JpaRepository<Revenue, Long> {

    List<Revenue> findByProject(Project project);

    @Modifying
    @Query("DELETE FROM Revenue r WHERE r.project.projectId = :projectId")
    void deleteByProjectId(@Param("projectId") Long projectId);
}
