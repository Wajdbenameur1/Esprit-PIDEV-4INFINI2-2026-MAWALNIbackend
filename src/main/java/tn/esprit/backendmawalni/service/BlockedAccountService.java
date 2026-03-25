package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.BlockedAccountRequestDTO;
import tn.esprit.backendmawalni.dto.BlockedAccountResponseDTO;
import tn.esprit.backendmawalni.dto.ProjectRequestDTO;
import tn.esprit.backendmawalni.dto.ProjectResponseDTO;
import tn.esprit.backendmawalni.entities.BlockedAccount;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.repository.BlockedAccountRepository;
import tn.esprit.backendmawalni.repository.CreditPackRepository;
import tn.esprit.backendmawalni.repository.ProjectRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BlockedAccountService {

    private final BlockedAccountRepository blockedAccountRepository;
    private final UserRepository userRepository;

    public BlockedAccountService(BlockedAccountRepository blockedAccountRepository,
                                 UserRepository userRepository) {
        this.blockedAccountRepository = blockedAccountRepository;
        this.userRepository = userRepository;
    }

    private BlockedAccountResponseDTO toDTO(BlockedAccount ba) {
        return BlockedAccountResponseDTO.builder()
                .blockedAccountId(ba.getBlockedAccountId())
                .amount(ba.getAmount())
                .durationMonths(ba.getDurationMonths())
                .interestRate(ba.getInterestRate())
                .startDate(ba.getStartDate())
                .endDate(ba.getEndDate())
                .status(ba.getStatus())
                .userId(ba.getUser() != null ? ba.getUser().getUserId() : null)
                .build();
    }

    // CREATE
    public BlockedAccountResponseDTO addBlockedAccount(Long userId, BlockedAccountRequestDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        BlockedAccount ba = new BlockedAccount();
        ba.setUser(user);
        ba.setAmount(dto.getAmount());
        ba.setDurationMonths(dto.getDurationMonths());
        ba.setInterestRate(dto.getInterestRate());

        ba.setStartDate(dto.getStartDate() != null ? dto.getStartDate() : LocalDateTime.now());
        ba.setStatus(dto.getStatus() != null ? dto.getStatus() : BlockedAccountStatus.ACTIVE);

        if (dto.getEndDate() != null) {
            ba.setEndDate(dto.getEndDate());
        } else if (ba.getDurationMonths() != null) {
            ba.setEndDate(ba.getStartDate().plusMonths(ba.getDurationMonths()));
        }

        return toDTO(blockedAccountRepository.save(ba));
    }

    // READ ALL
    public List<BlockedAccountResponseDTO> getAll() {
        return blockedAccountRepository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    // READ ONE
    public BlockedAccountResponseDTO getById(Long id) {
        return blockedAccountRepository.findById(id)
                .map(this::toDTO)
                .orElse(null);
    }

    // UPDATE (full)
    public BlockedAccountResponseDTO update(Long id, BlockedAccountRequestDTO dto) {
        BlockedAccount ba = blockedAccountRepository.findById(id).orElse(null);
        if (ba == null) return null;

        ba.setAmount(dto.getAmount());
        ba.setDurationMonths(dto.getDurationMonths());
        ba.setInterestRate(dto.getInterestRate());
        ba.setStartDate(dto.getStartDate());
        ba.setEndDate(dto.getEndDate());
        ba.setStatus(dto.getStatus());

        if (ba.getStartDate() == null) ba.setStartDate(LocalDateTime.now());
        if (ba.getStatus() == null) ba.setStatus(BlockedAccountStatus.ACTIVE);

        if (ba.getEndDate() == null && ba.getDurationMonths() != null) {
            ba.setEndDate(ba.getStartDate().plusMonths(ba.getDurationMonths()));
        }

        return toDTO(blockedAccountRepository.save(ba));
    }

    // UPDATE STATUS only
    public BlockedAccountResponseDTO updateStatus(Long id, BlockedAccountStatus status) {
        BlockedAccount ba = blockedAccountRepository.findById(id).orElse(null);
        if (ba == null) return null;

        ba.setStatus(status);
        return toDTO(blockedAccountRepository.save(ba));
    }

    // DELETE
    public void delete(Long id) {
        blockedAccountRepository.deleteById(id);
    }

    // READ BY USER
    public List<BlockedAccountResponseDTO> getByUser(Long userId) {
        return blockedAccountRepository.findByUser_UserId(userId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Service
    @RequiredArgsConstructor
    public static class ProjectService {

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

        // ✅ FIX : variable renommée "p" partout (avant : mélange de "project" et "p")
        // ✅ FIX : setCreditPackId() remplacé par setCreditPack(CreditPackDTO)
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

            // ✅ FIX : objet CreditPackDTO complet au lieu de setCreditPackId()
            if (p.getCreditPack() != null) {
                ProjectResponseDTO.CreditPackDTO packDTO = new ProjectResponseDTO.CreditPackDTO();
                packDTO.setPackId(p.getCreditPack().getPackId());
                packDTO.setName(p.getCreditPack().getName());
                dto.setCreditPack(packDTO);
            }

            return dto;
        }
    }
}