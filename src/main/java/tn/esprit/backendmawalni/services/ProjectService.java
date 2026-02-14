package tn.esprit.backendmawalni.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.ProjectRequestDTO;
import tn.esprit.backendmawalni.dto.ProjectResponseDTO;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.repositories.CreditPackRepository;
import tn.esprit.backendmawalni.repositories.ProjectRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final CreditPackRepository creditPackRepository;

    // ─── GET ALL ───
    public List<ProjectResponseDTO> getAll() {
        return projectRepository.findAll()
                .stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    // ─── GET BY ID ───
    public ProjectResponseDTO getById(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found with id: " + id));
        return toResponseDto(project);
    }

    // ─── CREATE ───
    public ProjectResponseDTO create(ProjectRequestDTO dto) {
        Project project = toEntity(dto);
        project.setCreatedAt(LocalDateTime.now());
        project.setUpdatedAt(LocalDateTime.now());
        return toResponseDto(projectRepository.save(project));
    }

    // ─── UPDATE ───
    public ProjectResponseDTO update(Long id, ProjectRequestDTO dto) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Project not found with id: " + id));

        updateEntity(project, dto);
        project.setUpdatedAt(LocalDateTime.now());

        return toResponseDto(projectRepository.save(project));
    }

    // ─── DELETE ───
    public boolean delete(Long id) {
        if (!projectRepository.existsById(id)) return false;
        projectRepository.deleteById(id);
        return true;
    }

    // ─── MAPPINGS ───
    private Project toEntity(ProjectRequestDTO dto) {
        Project p = new Project();
        p.setProjectName(dto.getProjectName());
        p.setStatus(dto.getStatus());
        p.setCalculatedMaxAmount(dto.getCalculatedMaxAmount());
        p.setRequestDate(dto.getRequestDate());
        p.setDecisionDate(dto.getDecisionDate());
        p.setClientConfirmation(dto.getClientConfirmation());
        p.setAdminComment(dto.getAdminComment());
        p.setDynamicFields(dto.getDynamicFields());

        if (dto.getCreditPackId() != null) {
            p.setCreditPack(
                    creditPackRepository.findById(dto.getCreditPackId())
                            .orElseThrow(() -> new RuntimeException("CreditPack not found with id: " + dto.getCreditPackId()))
            );
        }
        return p;
    }

    private void updateEntity(Project p, ProjectRequestDTO dto) {
        p.setProjectName(dto.getProjectName());
        p.setStatus(dto.getStatus());
        p.setCalculatedMaxAmount(dto.getCalculatedMaxAmount());
        p.setRequestDate(dto.getRequestDate());
        p.setDecisionDate(dto.getDecisionDate());
        p.setClientConfirmation(dto.getClientConfirmation());
        p.setAdminComment(dto.getAdminComment());
        p.setDynamicFields(dto.getDynamicFields());

        if (dto.getCreditPackId() != null) {
            p.setCreditPack(
                    creditPackRepository.findById(dto.getCreditPackId())
                            .orElseThrow(() -> new RuntimeException("CreditPack not found with id: " + dto.getCreditPackId()))
            );
        }
    }

    private ProjectResponseDTO toResponseDto(Project p) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.setProjectId(p.getProjectId());
        dto.setProjectName(p.getProjectName());
        dto.setStatus(p.getStatus());
        dto.setCalculatedMaxAmount(p.getCalculatedMaxAmount());
        dto.setRequestDate(p.getRequestDate());
        dto.setDecisionDate(p.getDecisionDate());
        dto.setClientConfirmation(p.getClientConfirmation());
        dto.setAdminComment(p.getAdminComment());
        dto.setCreatedAt(p.getCreatedAt());
        dto.setUpdatedAt(p.getUpdatedAt());
        dto.setDynamicFields(p.getDynamicFields());
        dto.setCreditPackId(p.getCreditPack() != null ? p.getCreditPack().getPackId() : null);
        return dto;
    }
}
