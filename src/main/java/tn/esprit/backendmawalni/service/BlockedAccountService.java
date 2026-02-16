package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.BlockedAccountRequestDTO;
import tn.esprit.backendmawalni.dto.BlockedAccountResponseDTO;
import tn.esprit.backendmawalni.entities.BlockedAccount;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.repository.BlockedAccountRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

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

        // defaults
        ba.setStartDate(dto.getStartDate() != null ? dto.getStartDate() : LocalDateTime.now());
        ba.setStatus(dto.getStatus() != null ? dto.getStatus() : BlockedAccountStatus.ACTIVE);

        // endDate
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

        // fix defaults
        if (ba.getStartDate() == null) ba.setStartDate(LocalDateTime.now());
        if (ba.getStatus() == null) ba.setStatus(BlockedAccountStatus.ACTIVE);

        // if endDate missing but duration exists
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
}
