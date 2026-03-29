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
import java.util.Random;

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
        try {
            Double finalAmount = calculateFinalAmount(
                    ba.getAmount(),
                    ba.getInterestRate(),
                    ba.getDurationMonths()
            );

            return BlockedAccountResponseDTO.builder()
                    .blockedAccountId(ba.getBlockedAccountId())
                    .amount(ba.getAmount())
                    .finalAmount(finalAmount)
                    .durationMonths(ba.getDurationMonths())
                    .interestRate(ba.getInterestRate())
                    .startDate(ba.getStartDate())
                    .endDate(ba.getEndDate())
                    .rib(ba.getRib())
                    .status(ba.getStatus())
                    .userId(ba.getUser() != null ? ba.getUser().getUserId() : null)
                    .clientName(ba.getUser() != null ? ba.getUser().getName() : "-")
                    .clientEmail(ba.getUser() != null ? ba.getUser().getEmail() : "-")
                    .build();

        } catch (Exception e) {
            System.out.println("ERROR IN toDTO() FOR ACCOUNT ID = "
                    + (ba != null ? ba.getBlockedAccountId() : null));
            e.printStackTrace();
            throw e;
        }
    }

    private Double calculateFinalAmount(Double amount, Double interestRate, Integer durationMonths) {
        if (amount == null || interestRate == null || durationMonths == null) {
            return 0.0;
        }

        return amount + (amount * (interestRate / 100.0) * durationMonths / 12.0);
    }

    private Double calculateInterestRate(Double amount, Integer durationMonths) {
        double rate;

        if (durationMonths == null) {
            rate = 0.0;
        } else if (durationMonths <= 3) {
            rate = 5.0;
        } else if (durationMonths <= 6) {
            rate = 5.75;
        } else {
            rate = 6.5;
        }

        if (amount != null && amount >= 5000) {
            rate += 0.25;
        }

        return rate;
    }

    private String generateUniqueRib() {
        Random random = new Random();
        String rib;

        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 20; i++) {
                sb.append(random.nextInt(10));
            }
            rib = sb.toString();
        } while (blockedAccountRepository.existsByRib(rib));

        return rib;
    }

    private void closeExpiredBlockedAccounts() {
        try {
            List<BlockedAccount> expiredAccounts =
                    blockedAccountRepository.findByStatusAndEndDateBefore(
                            BlockedAccountStatus.ACTIVE,
                            LocalDateTime.now()
                    );

            for (BlockedAccount account : expiredAccounts) {
                account.setStatus(BlockedAccountStatus.CLOSED);
            }

            if (!expiredAccounts.isEmpty()) {
                blockedAccountRepository.saveAll(expiredAccounts);
            }
        } catch (Exception e) {
            System.out.println("ERROR IN closeExpiredBlockedAccounts()");
            e.printStackTrace();
            throw e;
        }
    }

    // CREATE by current logged-in user
    public BlockedAccountResponseDTO addBlockedAccountForCurrentUser(String userEmail, BlockedAccountRequestDTO dto) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + userEmail));

        BlockedAccount ba = new BlockedAccount();
        ba.setUser(user);
        ba.setAmount(dto.getAmount());
        ba.setDurationMonths(dto.getDurationMonths());

        LocalDateTime startDate = LocalDateTime.now();
        ba.setStartDate(startDate);

        Double interestRate = calculateInterestRate(dto.getAmount(), dto.getDurationMonths());
        ba.setInterestRate(interestRate);

        if (dto.getDurationMonths() != null) {
            ba.setEndDate(startDate.plusMonths(dto.getDurationMonths()));
        }

        ba.setRib(generateUniqueRib());
        ba.setStatus(BlockedAccountStatus.PENDING);

        return toDTO(blockedAccountRepository.save(ba));
    }

    // Optional old create
    public BlockedAccountResponseDTO addBlockedAccount(Long userId, BlockedAccountRequestDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        BlockedAccount ba = new BlockedAccount();
        ba.setUser(user);
        ba.setAmount(dto.getAmount());
        ba.setDurationMonths(dto.getDurationMonths());

        LocalDateTime startDate = LocalDateTime.now();
        ba.setStartDate(startDate);

        Double interestRate = calculateInterestRate(dto.getAmount(), dto.getDurationMonths());
        ba.setInterestRate(interestRate);

        if (dto.getDurationMonths() != null) {
            ba.setEndDate(startDate.plusMonths(dto.getDurationMonths()));
        }

        ba.setRib(generateUniqueRib());
        ba.setStatus(BlockedAccountStatus.PENDING);

        return toDTO(blockedAccountRepository.save(ba));
    }

    // READ ALL
    public List<BlockedAccountResponseDTO> getAll() {
        try {
            System.out.println("GET ALL BLOCKED ACCOUNTS START");

            List<BlockedAccount> accounts = blockedAccountRepository.findAll();
            System.out.println("Blocked accounts found: " + accounts.size());

            List<BlockedAccountResponseDTO> result = accounts.stream()
                    .map(this::toDTO)
                    .toList();

            System.out.println("GET ALL BLOCKED ACCOUNTS SUCCESS");
            return result;

        } catch (Exception e) {
            System.out.println("ERROR IN getAll()");
            e.printStackTrace();
            throw e;
        }
    }

    // READ ONE
    public BlockedAccountResponseDTO getById(Long id) {
        try {
            closeExpiredBlockedAccounts();

            return blockedAccountRepository.findById(id)
                    .map(this::toDTO)
                    .orElse(null);

        } catch (Exception e) {
            System.out.println("ERROR IN getById() FOR ID = " + id);
            e.printStackTrace();
            throw e;
        }
    }

    // UPDATE (full)
    public BlockedAccountResponseDTO update(Long id, BlockedAccountRequestDTO dto) {
        BlockedAccount ba = blockedAccountRepository.findById(id).orElse(null);
        if (ba == null) return null;

        ba.setAmount(dto.getAmount());
        ba.setDurationMonths(dto.getDurationMonths());

        LocalDateTime startDate = ba.getStartDate();

        Double interestRate = calculateInterestRate(dto.getAmount(), dto.getDurationMonths());
        ba.setInterestRate(interestRate);

        if (dto.getDurationMonths() != null) {
            ba.setEndDate(startDate.plusMonths(dto.getDurationMonths()));
        } else {
            ba.setEndDate(null);
        }

        if (ba.getStatus() == null) {
            ba.setStatus(BlockedAccountStatus.PENDING);
        }

        if (ba.getRib() == null || ba.getRib().isBlank()) {
            ba.setRib(generateUniqueRib());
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
        try {
            closeExpiredBlockedAccounts();

            return blockedAccountRepository.findByUser_UserId(userId)
                    .stream()
                    .map(this::toDTO)
                    .toList();

        } catch (Exception e) {
            System.out.println("ERROR IN getByUser() FOR USER ID = " + userId);
            e.printStackTrace();
            throw e;
        }
    }

    // READ BY CURRENT LOGGED-IN USER
    public List<BlockedAccountResponseDTO> getByCurrentUser(String userEmail) {
        try {
            closeExpiredBlockedAccounts();

            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + userEmail));

            return blockedAccountRepository.findByUser_UserId(user.getUserId())
                    .stream()
                    .map(this::toDTO)
                    .toList();

        } catch (Exception e) {
            System.out.println("ERROR IN getByCurrentUser() FOR EMAIL = " + userEmail);
            e.printStackTrace();
            throw e;
        }
    }
}