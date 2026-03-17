package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.CreditScoreRequestDTO;
import tn.esprit.backendmawalni.dto.CreditScoreResponseDTO;
import tn.esprit.backendmawalni.entities.CreditScore;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.CreditScoreRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CreditScoreService {

    private final CreditScoreRepository creditScoreRepository;
    private final UserRepository userRepository;

    public CreditScoreService(CreditScoreRepository creditScoreRepository,
                              UserRepository userRepository) {
        this.creditScoreRepository = creditScoreRepository;
        this.userRepository = userRepository;
    }

    /**
     * Convert entity to Response DTO
     */
    private CreditScoreResponseDTO toDTO(CreditScore cs) {
        return CreditScoreResponseDTO.builder()
                .creditScoreId(cs.getCreditScoreId())
                .scoreValue(cs.getScoreValue())
                .lastUpdated(cs.getLastUpdated())
                .userId(cs.getUser() != null ? cs.getUser().getUserId() : null)
                .build();
    }

    // ================= CREATE =================

    /**
     * Create a CreditScore for a specific user (OneToOne relation).
     * A user can only have one CreditScore.
     */
    public CreditScoreResponseDTO addCreditScore(Long userId, CreditScoreRequestDTO dto) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Enforce OneToOne constraint
        if (creditScoreRepository.existsByUser_UserId(userId)) {
            throw new IllegalStateException("This user already has a CreditScore");
        }

        CreditScore cs = new CreditScore();
        cs.setUser(user);
        cs.setScoreValue(dto.getScoreValue());
        cs.setLastUpdated(LocalDateTime.now());

        return toDTO(creditScoreRepository.save(cs));
    }

    // ================= READ ALL =================

    public List<CreditScoreResponseDTO> getAll() {
        return creditScoreRepository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // ================= READ ONE =================

    public CreditScoreResponseDTO getById(Long id) {
        return creditScoreRepository.findById(id)
                .map(this::toDTO)
                .orElse(null);
    }

    // ================= READ BY USER =================

    /**
     * Since relation is OneToOne, we return a single CreditScore.
     */
    public CreditScoreResponseDTO getByUser(Long userId) {
        return creditScoreRepository.findByUser_UserId(userId)
                .map(this::toDTO)
                .orElse(null);
    }

    // ================= UPDATE =================

    public CreditScoreResponseDTO update(Long id, CreditScoreRequestDTO dto) {

        CreditScore cs = creditScoreRepository.findById(id).orElse(null);
        if (cs == null) return null;

        cs.setScoreValue(dto.getScoreValue());
        cs.setLastUpdated(LocalDateTime.now());

        return toDTO(creditScoreRepository.save(cs));
    }

    // ================= DELETE =================

    public void delete(Long id) {
        creditScoreRepository.deleteById(id);
    }
}
