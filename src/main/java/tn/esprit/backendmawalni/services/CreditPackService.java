package tn.esprit.backendmawalni.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.CreditPack;
import tn.esprit.backendmawalni.repositories.CreditPackRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CreditPackService {

    private final CreditPackRepository creditPackRepository;

    // ─── GET ALL ───
    public List<CreditPack> getAll() {
        return creditPackRepository.findAll();
    }

    // ─── GET BY ID ───
    public CreditPack getById(Long id) {
        return creditPackRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("CreditPack not found with id: " + id));
    }

    // ─── CREATE ───
    public CreditPack create(CreditPack creditPack) {
        return creditPackRepository.save(creditPack);
    }

    // ─── UPDATE ───
    public CreditPack update(Long id, CreditPack updatedPack) {
        CreditPack existing = creditPackRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("CreditPack not found with id: " + id));
        existing.setName(updatedPack.getName());
        existing.setSector(updatedPack.getSector());
        existing.setDescription(updatedPack.getDescription());
        existing.setMaxRatioOnSalary(updatedPack.getMaxRatioOnSalary());
        return creditPackRepository.save(existing);
    }

    // ─── DELETE ───
    public boolean delete(Long id) {
        if (!creditPackRepository.existsById(id)) {
            return false;
        }
        creditPackRepository.deleteById(id);
        return true;
    }
}
