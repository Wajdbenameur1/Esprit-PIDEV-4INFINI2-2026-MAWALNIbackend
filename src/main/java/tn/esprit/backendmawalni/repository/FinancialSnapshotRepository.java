package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.FinancialSnapshot;

import java.util.List;

public interface FinancialSnapshotRepository extends JpaRepository<FinancialSnapshot, Long> {

    List<FinancialSnapshot> findByProject_ProjectIdOrderBySnapshotDateDesc(Long projectId);

    List<FinancialSnapshot> findByUser_UserIdOrderBySnapshotDateDesc(Long userId);
}