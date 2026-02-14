package tn.esprit.backendmawalni.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Expenses;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.repositories.ExpensesRepository;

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
}
