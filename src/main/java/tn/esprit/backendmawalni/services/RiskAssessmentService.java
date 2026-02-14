package tn.esprit.backendmawalni.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Expenses;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.Revenue;
import tn.esprit.backendmawalni.entities.RiskAssessment;
import tn.esprit.backendmawalni.repositories.RiskAssessmentRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RiskAssessmentService {

    private final RiskAssessmentRepository riskRepository;
    private final RevenueService revenueService;
    private final ExpensesService expensesService;

    // ─── CALCUL DU RISQUE ───
    public RiskAssessment calculateRisk(Project project) {
        List<Revenue> revenues = revenueService.getByProject(project);
        List<Expenses> expenses = expensesService.getByProject(project);

        double totalRevenue = revenues.stream().mapToDouble(Revenue::getAmount).sum();
        double totalExpenses = expenses.stream().mapToDouble(Expenses::getAmount).sum();
        double cashFlow = totalRevenue - totalExpenses;

        RiskAssessment risk = new RiskAssessment();
        risk.setProject(project);
        risk.setCashFlow(cashFlow);
        risk.setAssessmentDate(LocalDate.now());

        // ⚠️ Ici tu peux ajouter d'autres calculs : debtRatio, salary, creditScore, sectorRisk, etc.

        return riskRepository.save(risk);
    }

    // ─── GET ALL ───
    public List<RiskAssessment> getAll() {
        return riskRepository.findAll();
    }

    // Optionnel : GET BY ID
    public RiskAssessment getById(Long id) {
        return riskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("RiskAssessment not found with id: " + id));
    }

    // Optionnel : DELETE
    public boolean delete(Long id) {
        if (!riskRepository.existsById(id)) return false;
        riskRepository.deleteById(id);
        return true;
    }
}
