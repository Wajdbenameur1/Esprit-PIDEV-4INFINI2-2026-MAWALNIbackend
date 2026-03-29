package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Expenses;
import tn.esprit.backendmawalni.entities.Project;

import java.util.List;

public interface ExpensesRepository extends JpaRepository<Expenses, Long> {
    List<Expenses> findByProject(Project project);
    void deleteByProject_ProjectId(Long projectId);
}
