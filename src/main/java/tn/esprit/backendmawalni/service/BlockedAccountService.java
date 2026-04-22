package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.BlockedAccountRequestDTO;
import tn.esprit.backendmawalni.dto.BlockedAccountResponseDTO;
import tn.esprit.backendmawalni.entities.BlockedAccount;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountProductType;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.entities.enums.InterestCalculationMode;
import tn.esprit.backendmawalni.repository.BlockedAccountRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
public class BlockedAccountService {

    private static final double FIXED_SAVINGS_RATE = 5.0;
    private static final double LONG_TERM_PENALTY_RATE = 30.0;

    private final BlockedAccountRepository blockedAccountRepository;
    private final UserRepository userRepository;
    private final TmmService tmmService;

    public BlockedAccountService(BlockedAccountRepository blockedAccountRepository,
                                 UserRepository userRepository,
                                 TmmService tmmService) {
        this.blockedAccountRepository = blockedAccountRepository;
        this.userRepository = userRepository;
        this.tmmService = tmmService;
    }

    private BlockedAccountResponseDTO toDTO(BlockedAccount ba) {
        try {
            Double finalAmount = calculateFinalAmount(ba);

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
                    .productType(ba.getProductType() != null ? ba.getProductType().name() : null)
                    .interestCalculationMode(
                            ba.getInterestCalculationMode() != null ? ba.getInterestCalculationMode().name() : null
                    )
                    .baseTmm(ba.getBaseTmm())
                    .penaltyRate(ba.getPenaltyRate())
                    .refundedAmount(ba.getRefundedAmount())
                    .elapsedYears(ba.getElapsedYearsAtWithdrawal())
                    .build();

        } catch (Exception e) {
            System.out.println("ERROR IN toDTO() FOR ACCOUNT ID = "
                    + (ba != null ? ba.getBlockedAccountId() : null));
            e.printStackTrace();
            throw e;
        }
    }

    private boolean isShortTerm(Integer durationMonths) {
        return durationMonths != null && durationMonths < 36;
    }

    private Double calculateFinalAmount(BlockedAccount ba) {
        if (ba == null || ba.getAmount() == null || ba.getDurationMonths() == null) {
            return 0.0;
        }

        if (ba.getStatus() == BlockedAccountStatus.WITHDRAWN_EARLY && ba.getRefundedAmount() != null) {
            return ba.getRefundedAmount();
        }

        if (ba.getInterestRate() == null || ba.getProductType() == null) {
            return ba.getAmount();
        }

        if (ba.getProductType() == BlockedAccountProductType.EPARGNE_FIXE) {
            return ba.getAmount()
                    + (ba.getAmount() * (ba.getInterestRate() / 100.0) * ba.getDurationMonths() / 12.0);
        }

        double years = ba.getDurationMonths() / 12.0;
        return ba.getAmount() * Math.pow(1 + (ba.getInterestRate() / 100.0), years);
    }

    private Double calculateInterestRateFromTmm(Double tmm) {
        if (tmm == null) {
            return 0.0;
        }

        double rate = tmm - 2.0;

        if (rate < 1.0) {
            rate = 1.0;
        }

        return Math.round(rate * 100.0) / 100.0;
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

    private void applyProductRules(BlockedAccount ba, Integer durationMonths) {
        if (isShortTerm(durationMonths)) {
            ba.setProductType(BlockedAccountProductType.EPARGNE_FIXE);
            ba.setInterestCalculationMode(InterestCalculationMode.FIXED_SIMPLE);
            ba.setPenaltyRate(0.0);
            ba.setBaseTmm(null);

            if (ba.getStatus() == BlockedAccountStatus.ACTIVE) {
                ba.setInterestRate(FIXED_SAVINGS_RATE);
            } else {
                ba.setInterestRate(null);
            }
        } else {
            ba.setProductType(BlockedAccountProductType.COMPTE_BLOQUE_LONG_TERME);
            ba.setInterestCalculationMode(InterestCalculationMode.TMM_COMPOUND);
            ba.setPenaltyRate(LONG_TERM_PENALTY_RATE);

            if (ba.getStatus() != BlockedAccountStatus.ACTIVE) {
                ba.setInterestRate(null);
                ba.setBaseTmm(null);
            }
        }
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

    public BlockedAccountResponseDTO addBlockedAccountForCurrentUser(String userEmail, BlockedAccountRequestDTO dto) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + userEmail));

        BlockedAccount ba = new BlockedAccount();
        ba.setUser(user);
        ba.setAmount(dto.getAmount());
        ba.setDurationMonths(dto.getDurationMonths());

        LocalDateTime startDate = LocalDateTime.now();
        ba.setStartDate(startDate);

        if (dto.getDurationMonths() != null) {
            ba.setEndDate(startDate.plusMonths(dto.getDurationMonths()));
        }

        ba.setRib(generateUniqueRib());
        ba.setStatus(BlockedAccountStatus.PENDING);
        ba.setRefundedAmount(null);
        ba.setElapsedYearsAtWithdrawal(null);

        applyProductRules(ba, dto.getDurationMonths());

        return toDTO(blockedAccountRepository.save(ba));
    }

    public BlockedAccountResponseDTO addBlockedAccount(Long userId, BlockedAccountRequestDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        BlockedAccount ba = new BlockedAccount();
        ba.setUser(user);
        ba.setAmount(dto.getAmount());
        ba.setDurationMonths(dto.getDurationMonths());

        LocalDateTime startDate = LocalDateTime.now();
        ba.setStartDate(startDate);

        if (dto.getDurationMonths() != null) {
            ba.setEndDate(startDate.plusMonths(dto.getDurationMonths()));
        }

        ba.setRib(generateUniqueRib());
        ba.setStatus(BlockedAccountStatus.PENDING);
        ba.setRefundedAmount(null);
        ba.setElapsedYearsAtWithdrawal(null);

        applyProductRules(ba, dto.getDurationMonths());

        return toDTO(blockedAccountRepository.save(ba));
    }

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

    public BlockedAccountResponseDTO update(Long id, BlockedAccountRequestDTO dto) {
        BlockedAccount ba = blockedAccountRepository.findById(id).orElse(null);
        if (ba == null) return null;

        if (ba.getStatus() == BlockedAccountStatus.ACTIVE
                || ba.getStatus() == BlockedAccountStatus.CLOSED
                || ba.getStatus() == BlockedAccountStatus.WITHDRAWN_EARLY) {
            throw new IllegalStateException("This blocked account can no longer be edited");
        }

        ba.setAmount(dto.getAmount());
        ba.setDurationMonths(dto.getDurationMonths());

        LocalDateTime startDate = ba.getStartDate();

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

        ba.setRefundedAmount(null);
        ba.setElapsedYearsAtWithdrawal(null);

        applyProductRules(ba, dto.getDurationMonths());

        return toDTO(blockedAccountRepository.save(ba));
    }

    public BlockedAccountResponseDTO updateStatus(Long id, BlockedAccountStatus status) {
        try {
            System.out.println("=== UPDATE STATUS START ===");
            System.out.println("ID = " + id);
            System.out.println("STATUS = " + status);

            BlockedAccount ba = blockedAccountRepository.findById(id).orElse(null);
            if (ba == null) {
                System.out.println("ACCOUNT NOT FOUND");
                return null;
            }

            System.out.println("ACCOUNT FOUND, CURRENT STATUS = " + ba.getStatus());

            if (status == BlockedAccountStatus.ACTIVE) {
                if (ba.getDurationMonths() == null) {
                    throw new IllegalStateException("Duration is required before activation");
                }

                if (isShortTerm(ba.getDurationMonths())) {
                    ba.setProductType(BlockedAccountProductType.EPARGNE_FIXE);
                    ba.setInterestCalculationMode(InterestCalculationMode.FIXED_SIMPLE);
                    ba.setInterestRate(FIXED_SAVINGS_RATE);
                    ba.setBaseTmm(null);
                    ba.setPenaltyRate(0.0);
                } else {
                    Double currentTmm = tmmService.getCurrentTmm();
                    System.out.println("CURRENT TMM = " + currentTmm);

                    Double appliedRate = calculateInterestRateFromTmm(currentTmm);
                    System.out.println("APPLIED RATE = " + appliedRate);

                    ba.setProductType(BlockedAccountProductType.COMPTE_BLOQUE_LONG_TERME);
                    ba.setInterestCalculationMode(InterestCalculationMode.TMM_COMPOUND);
                    ba.setBaseTmm(currentTmm);
                    ba.setInterestRate(appliedRate);
                    ba.setPenaltyRate(LONG_TERM_PENALTY_RATE);
                }

                ba.setStatus(BlockedAccountStatus.ACTIVE);

                System.out.println("BEFORE SAVE");
                BlockedAccount saved = blockedAccountRepository.saveAndFlush(ba);
                System.out.println("AFTER SAVE");

                BlockedAccountResponseDTO dto = toDTO(saved);
                System.out.println("AFTER DTO");
                return dto;
            }

            if (status == BlockedAccountStatus.REJECTED) {
                ba.setStatus(BlockedAccountStatus.REJECTED);
                return toDTO(blockedAccountRepository.saveAndFlush(ba));
            }

            ba.setStatus(status);
            return toDTO(blockedAccountRepository.saveAndFlush(ba));

        } catch (Exception e) {
            System.out.println("=== ERROR IN updateStatus() ===");
            e.printStackTrace();
            throw e;
        }
    }

    public void delete(Long id) {
        blockedAccountRepository.deleteById(id);
    }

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

    public Double getCurrentTmmForTest() {
        return tmmService.getCurrentTmm();
    }
}