package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.Revenue;

import java.util.List;

public interface RevenueRepository extends JpaRepository<Revenue, Long> {

    // Spring Data JPA génère la requête depuis le nom de la méthode :
    // Revenue.project.projectId = project_id dans la table
    List<Revenue> findByProject_ProjectId(Long projectId);
    List<Revenue> findByProject(Project project);

    List<Revenue> findByUser_UserId(Long userId);

    @Modifying
    @Query("DELETE FROM Revenue r WHERE r.project.projectId = :projectId")
    void deleteByProjectId(@Param("projectId") Long projectId);
}