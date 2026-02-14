package tn.esprit.backendmawalni.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.Revenue;
import tn.esprit.backendmawalni.repositories.RevenueRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RevenueService {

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
