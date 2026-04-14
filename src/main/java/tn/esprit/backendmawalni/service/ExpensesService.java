package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.ExpensesRequestDTO;
import tn.esprit.backendmawalni.dto.ExpensesResponseDTO;
import tn.esprit.backendmawalni.entities.Expenses;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.ExpensesRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.repository.ProjectRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExpensesService {

    private final ExpensesRepository expensesRepository;
    private final UserRepository     userRepository;
    private final ProjectRepository  projectRepository;

    // ─── GET ALL (retourne DTOs) ───
    public List<ExpensesResponseDTO> getAllDTO() {
        return expensesRepository.findAll()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    // ─── GET ALL (entités brutes — gardé pour compatibilité interne) ───
    public List<Expenses> getAll() {
        return expensesRepository.findAll();
    }

    // ─── GET BY ID DTO ───
    public ExpensesResponseDTO getByIdDTO(Long id) {
        return expensesRepository.findById(id)
                .map(this::toDTO)
                .orElse(null);
    }

    // ─── GET BY ID (entité) ───
    public Expenses getById(Long id) {
        return expensesRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Expense not found with id: " + id));
    }

    // ─── CREATE FROM DTO ───
    public ExpensesResponseDTO createFromDTO(ExpensesRequestDTO dto) {
        Expenses expense = new Expenses();
        expense.setCategory(dto.getCategory());
        expense.setAmount(dto.getAmount());
        expense.setDate(dto.getDate());
        expense.setRecurring(dto.getRecurring());

        if (dto.getUserId() != null) {
            userRepository.findById(dto.getUserId())
                    .ifPresent(expense::setUser);
        }
        if (dto.getProjectId() != null) {
            projectRepository.findById(dto.getProjectId())
                    .ifPresent(expense::setProject);
        }
        return toDTO(expensesRepository.save(expense));
    }

    // ─── UPDATE FROM DTO ───
    public ExpensesResponseDTO updateFromDTO(Long id, ExpensesRequestDTO dto) {
        Optional<Expenses> opt = expensesRepository.findById(id);
        if (opt.isEmpty()) return null;

        Expenses expense = opt.get();
        expense.setCategory(dto.getCategory());
        expense.setAmount(dto.getAmount());
        expense.setDate(dto.getDate());
        expense.setRecurring(dto.getRecurring());

        if (dto.getUserId() != null) {
            userRepository.findById(dto.getUserId())
                    .ifPresent(expense::setUser);
        }
        if (dto.getProjectId() != null) {
            projectRepository.findById(dto.getProjectId())
                    .ifPresent(expense::setProject);
        } else {
            expense.setProject(null);
        }
        return toDTO(expensesRepository.save(expense));
    }

    // ─── CREATE (entité brute — gardé pour compatibilité) ───
    public Expenses create(Expenses expense) {
        return expensesRepository.save(expense);
    }

    // ─── UPDATE (entité brute) ───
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
        if (!expensesRepository.existsById(id)) return false;
        expensesRepository.deleteById(id);
        return true;
    }

    // ─── GET BY PROJECT ───
    public List<Expenses> getExpenses(Long projectId) {
        return expensesRepository.findByProject_ProjectId(projectId);

    }
    public List<Expenses> getByProject(Project project) {
        return expensesRepository.findByProject_ProjectId(project.getProjectId());
    }

    // ─── MAPPER ───
    private ExpensesResponseDTO toDTO(Expenses e) {
        ExpensesResponseDTO dto = new ExpensesResponseDTO();
        dto.setExpenseId(e.getExpenseId());
        dto.setCategory(e.getCategory());
        dto.setAmount(e.getAmount());
        dto.setDate(e.getDate());
        dto.setRecurring(e.getRecurring());
        dto.setProjectId(e.getProject() != null ? e.getProject().getProjectId() : null);
        dto.setUserId(e.getUser() != null ? e.getUser().getUserId() : null);
        return dto;
    }
}