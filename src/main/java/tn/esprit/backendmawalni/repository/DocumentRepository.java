package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.Document;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByProject_ProjectId(Long projectId);

    @Modifying
    @Query("DELETE FROM Document d WHERE d.project.projectId = :projectId")
    void deleteByProjectId(@Param("projectId") Long projectId);
}
