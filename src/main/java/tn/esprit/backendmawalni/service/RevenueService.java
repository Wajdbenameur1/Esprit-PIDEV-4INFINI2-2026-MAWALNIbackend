package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.RevenueRequestDTO;
import tn.esprit.backendmawalni.dto.RevenueResponseDTO;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.Revenue;
import tn.esprit.backendmawalni.repository.ProjectRepository;
import tn.esprit.backendmawalni.repository.RevenueRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RevenueService {

    private final RevenueRepository revenueRepository;
    private final UserRepository    userRepository;
    private final ProjectRepository projectRepository;

    // ─── GET ALL (DTOs) ───
    public List<RevenueResponseDTO> getAllDTO() {
        return revenueRepository.findAll()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    // ─── GET ALL (entités) ───
    public List<Revenue> getAll() {
        return revenueRepository.findAll();
    }

    // ─── GET BY ID DTO ───
    public RevenueResponseDTO getByIdDTO(Long id) {
        return revenueRepository.findById(id)
                .map(this::toDTO)
                .orElse(null);
    }

    // ─── GET BY ID (entité) ───
    public Revenue getById(Long id) {
        return revenueRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Revenue not found with id: " + id));
    }

    // ─── CREATE FROM DTO ───
    public RevenueResponseDTO createFromDTO(RevenueRequestDTO dto) {
        Revenue revenue = new Revenue();
        revenue.setSource(dto.getSource());
        revenue.setAmount(dto.getAmount());
        revenue.setDate(dto.getDate());
        revenue.setRecurring(dto.getRecurring());

        if (dto.getUserId() != null) {
            userRepository.findById(dto.getUserId())
                    .ifPresent(revenue::setUser);
        }
        if (dto.getProjectId() != null) {
            projectRepository.findById(dto.getProjectId())
                    .ifPresent(revenue::setProject);
        }
        return toDTO(revenueRepository.save(revenue));
    }

    // ─── UPDATE FROM DTO ───
    public RevenueResponseDTO updateFromDTO(Long id, RevenueRequestDTO dto) {
        Optional<Revenue> opt = revenueRepository.findById(id);
        if (opt.isEmpty()) return null;

        Revenue revenue = opt.get();
        revenue.setSource(dto.getSource());
        revenue.setAmount(dto.getAmount());
        revenue.setDate(dto.getDate());
        revenue.setRecurring(dto.getRecurring());

        if (dto.getUserId() != null) {
            userRepository.findById(dto.getUserId())
                    .ifPresent(revenue::setUser);
        }
        if (dto.getProjectId() != null) {
            projectRepository.findById(dto.getProjectId())
                    .ifPresent(revenue::setProject);
        } else {
            revenue.setProject(null);
        }
        return toDTO(revenueRepository.save(revenue));
    }

    // ─── CREATE (entité brute) ───
    public Revenue create(Revenue revenue) {
        return revenueRepository.save(revenue);
    }

    // ─── UPDATE (entité brute) ───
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

    // ─── MAPPER ───
    private RevenueResponseDTO toDTO(Revenue r) {
        RevenueResponseDTO dto = new RevenueResponseDTO();
        dto.setRevenueId(r.getRevenueId());
        dto.setSource(r.getSource());
        dto.setAmount(r.getAmount());
        dto.setDate(r.getDate());
        dto.setRecurring(r.getRecurring());
        dto.setProjectId(r.getProject() != null ? r.getProject().getProjectId() : null);
        dto.setUserId(r.getUser() != null ? r.getUser().getUserId() : null);
        return dto;
    }
}