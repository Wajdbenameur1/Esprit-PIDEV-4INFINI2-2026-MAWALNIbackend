package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.FinancialSnapshot;

public interface FinancialSnapshotRepository extends JpaRepository<FinancialSnapshot, Long> {
    void deleteByProject_ProjectId(Long projectId);
}