package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.Expenses;

import java.util.List;

public interface ExpensesRepository extends JpaRepository<Expenses, Long> {

    // Spring Data JPA génère automatiquement la requête SQL :
    // SELECT * FROM expenses WHERE project_id = ?
    List<Expenses> findByProject_ProjectId(Long projectId);

    List<Expenses> findByUser_UserId(Long userId);
}