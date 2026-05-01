package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.CreditScoreRequestDTO;
import tn.esprit.backendmawalni.dto.CreditScoreResponseDTO;
import tn.esprit.backendmawalni.dto.ScoringUserDTO;
import tn.esprit.backendmawalni.entities.CreditScore;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.repository.CreditScoreRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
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

    private CreditScoreResponseDTO toDTO(CreditScore cs) {
        if (cs == null) {
            return null;
        }

        return CreditScoreResponseDTO.builder()
                .creditScoreId(cs.getCreditScoreId())
                .scoreValue(cs.getScoreValue())
                .lastUpdated(cs.getLastUpdated())
                .userId(cs.getUser() != null ? cs.getUser().getUserId() : null)
                .build();
    }

    // ================= USERS FOR SCORING PAGE =================

    public List<ScoringUserDTO> getUsersForScoring() {

        List<User> clients = userRepository.findAllByRole(Role.Clients);
        List<CreditScore> allScores = creditScoreRepository.findAll();

        return clients.stream()
                .map(user -> {
                    Double scoreValue = allScores.stream()
                            .filter(score -> score.getUser() != null)
                            .filter(score -> score.getUser().getUserId() != null)
                            .filter(score -> score.getUser().getUserId().equals(user.getUserId()))
                            .max(Comparator.comparing(
                                    CreditScore::getLastUpdated,
                                    Comparator.nullsLast(Comparator.naturalOrder())
                            ))
                            .map(CreditScore::getScoreValue)
                            .orElse(null);

                    return new ScoringUserDTO(
                            user.getUserId(),
                            user.getName(),
                            user.getEmail(),
                            user.getRole() != null ? user.getRole().name() : null,
                            user.getStatus() != null ? user.getStatus().name() : null,
                            isActiveUser(user),
                            scoreValue
                    );
                })
                .toList();
    }

    private Boolean isActiveUser(User user) {
        if (user == null || user.getStatus() == null) {
            return true;
        }

        String status = user.getStatus().name();

        return status.equalsIgnoreCase("ACTIVE")
                || status.equalsIgnoreCase("ACTIF")
                || status.equalsIgnoreCase("ACTIVE_USER")
                || status.equalsIgnoreCase("ENABLED");
    }

    // ================= CREATE =================

    public CreditScoreResponseDTO addCreditScore(Long userId, CreditScoreRequestDTO dto) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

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

    public CreditScoreResponseDTO getByUser(Long userId) {
        return creditScoreRepository.findByUser_UserId(userId)
                .map(this::toDTO)
                .orElse(null);
    }

    // ================= UPDATE =================

    public CreditScoreResponseDTO update(Long id, CreditScoreRequestDTO dto) {

        CreditScore cs = creditScoreRepository.findById(id).orElse(null);

        if (cs == null) {
            return null;
        }

        cs.setScoreValue(dto.getScoreValue());
        cs.setLastUpdated(LocalDateTime.now());

        return toDTO(creditScoreRepository.save(cs));
    }

    // ================= DELETE =================

    public void delete(Long id) {
        creditScoreRepository.deleteById(id);
    }
}