package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.FinancialSnapshot;

import java.util.List;

public interface FinancialSnapshotRepository extends JpaRepository<FinancialSnapshot, Long> {

    List<FinancialSnapshot> findByProject_ProjectIdOrderBySnapshotDateDesc(Long projectId);

    List<FinancialSnapshot> findByUser_UserIdOrderBySnapshotDateDesc(Long userId);

    List<FinancialSnapshot> findByProject_ProjectId(Long projectId);

    // ── NOUVELLE méthode : agrégation pour DSO1 ──────────────
    // Retourne une liste avec UN seul élément :
    // [0] = avg(cashFlow)
    // [1] = min(cashFlow)
    // [2] = max(cashFlow)
    // [3] = stddev(cashFlow)   ← NULL si 1 seul snapshot
    // [4] = avg(debtRatio)
    //
    // NOTE : STDDEV n'est pas supporté par tous les dialectes JPA.
    // Si ton DB est MySQL → ça marche. Si H2 (tests) → utilise
    // la version sans STDDEV ci-dessous.
    @Query("""
        SELECT
            AVG(fs.cashFlow),
            MIN(fs.cashFlow),
            MAX(fs.cashFlow),
            STDDEV(fs.cashFlow),
            AVG(fs.debtRatio)
        FROM FinancialSnapshot fs
        WHERE fs.project.projectId = :projectId
    """)
    List<Object[]> aggregateByProject(@Param("projectId") Long projectId);
}