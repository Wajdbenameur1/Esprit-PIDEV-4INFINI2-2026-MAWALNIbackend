package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.Project;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByUser_UserId(Long userId);

    // ✅ AJOUT IMPORTANT
    List<Project> findByUser_UserIdAndCreditPack_PackId(Long userId, Long packId);

    @Query("SELECT p.projectId FROM Project p WHERE p.creditPack.packId = :packId")
    List<Long> findProjectIdsByPackId(@Param("packId") Long packId);

    @Modifying
    @Query("DELETE FROM Project p WHERE p.creditPack.packId = :packId")
    void deleteByPackId(@Param("packId") Long packId);
}
