package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Expenses;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.Revenue;
import tn.esprit.backendmawalni.repository.ExpensesRepository;
import tn.esprit.backendmawalni.repository.RevenueRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpensesService {

    private final ExpensesRepository expensesRepository;

    // ─── GET ALL ───
    public List<Expenses> getAll() {
        return expensesRepository.findAll();
    }

    // ─── GET BY ID ───
    public Expenses getById(Long id) {
        return expensesRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Expense not found with id: " + id));
    }

    // ─── CREATE ───
    public Expenses create(Expenses expense) {
        return expensesRepository.save(expense);
    }

    // ─── UPDATE ───
    public Expenses update(Long id, Expenses expenseDetails) {
        Expenses expense = getById(id);
        expense.setCategory(expenseDetails.getCategory());
        expense.setAmount(expenseDetails.getAmount());
        expense.setDate(expenseDetails.getDate());
        expense.setRecurring(expenseDetails.getRecurring());
        expense.setProject(expenseDetails.getProject());
        expense.setUser(expenseDetails.getUser());
        return expensesRepository.save(expense);
    }

    // ─── DELETE ───
    public boolean delete(Long id) {
        if (!expensesRepository.existsById(id)) {
            return false;
        }
        expensesRepository.deleteById(id);
        return true;
    }

    // ─── GET BY PROJECT ───
    public List<Expenses> getByProject(Project project) {
        return expensesRepository.findByProject(project);
    }

    @Service
    @RequiredArgsConstructor
    public static class RevenueService {

        private final RevenueRepository revenueRepository;

        // ─── GET ALL ───
        public List<Revenue> getAll() {
            return revenueRepository.findAll();
        }

        // ─── GET BY ID ───
        public Revenue getById(Long id) {
            return revenueRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Revenue not found with id: " + id));
        }

        // ─── CREATE ───
        public Revenue create(Revenue revenue) {
            return revenueRepository.save(revenue);
        }

        // ─── UPDATE ───
        public Revenue update(Long id, Revenue revenueDetails) {
            Revenue revenue = getById(id);
            revenue.setSource(revenueDetails.getSource());
            revenue.setAmount(revenueDetails.getAmount());
            revenue.setDate(revenueDetails.getDate());
            revenue.setRecurring(revenueDetails.getRecurring());
            revenue.setProject(revenueDetails.getProject());
            revenue.setUser(revenueDetails.getUser());
            return revenueRepository.save(revenue);
        }

        // ─── DELETE ───
        public boolean delete(Long id) {
            if (!revenueRepository.existsById(id)) return false;
            revenueRepository.deleteById(id);
            return true;
        }

        // ─── GET BY PROJECT ───
        public List<Revenue> getByProject(Project project) {
            return revenueRepository.findByProject(project);
        }
    }
}
