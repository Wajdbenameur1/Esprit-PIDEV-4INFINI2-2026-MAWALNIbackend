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
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
public class BlockedAccountService {

    private static final double LONG_TERM_PENALTY_RATE = 30.0;

    private final BlockedAccountRepository blockedAccountRepository;
    private final UserRepository userRepository;
    private final TmmService tmmService;
    private final NotificationService notificationService;

    public BlockedAccountService(BlockedAccountRepository blockedAccountRepository,
                                 UserRepository userRepository,
                                 TmmService tmmService,
                                 NotificationService notificationService) {
        this.blockedAccountRepository = blockedAccountRepository;
        this.userRepository = userRepository;
        this.tmmService = tmmService;
        this.notificationService = notificationService;
    }

    private BlockedAccountResponseDTO toDTO(BlockedAccount ba) {
        try {
            Double finalAmount = calculateFinalAmount(ba);
            boolean maturityReached = isMaturityReached(ba);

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
                    .accountDisplayType(getAccountDisplayType(ba))
                    .maturityReached(maturityReached)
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

    private boolean isMaturityReached(BlockedAccount ba) {
        return ba != null
                && ba.getEndDate() != null
                && !LocalDateTime.now().isBefore(ba.getEndDate());
    }

    private String getAccountDisplayType(BlockedAccount ba) {
        if (ba == null || ba.getDurationMonths() == null) {
            return "UNKNOWN";
        }

        return ba.getDurationMonths() >= 36 ? "COMPTE_BLOQUE" : "COMPTE_EPARGNE";
    }

    private Double calculateFinalAmount(BlockedAccount ba) {
        if (ba == null || ba.getAmount() == null || ba.getDurationMonths() == null) {
            return 0.0;
        }

        if (ba.getStatus() == BlockedAccountStatus.WITHDRAWN_EARLY && ba.getRefundedAmount() != null) {
            return roundAmount(ba.getRefundedAmount());
        }

        if (ba.getInterestRate() == null || ba.getProductType() == null) {
            return roundAmount(ba.getAmount());
        }

        /*
         * Compte pas encore actif:
         * on garde le capital affiché comme finalAmount,
         * mais baseTmm + interestRate sont bien stockés en DB.
         */
        if (ba.getStatus() == BlockedAccountStatus.PENDING_PAYMENT
                || ba.getStatus() == BlockedAccountStatus.PENDING_ADMIN_APPROVAL
                || ba.getStatus() == BlockedAccountStatus.REJECTED) {
            return roundAmount(ba.getAmount());
        }

        if (ba.getProductType() == BlockedAccountProductType.EPARGNE_FIXE) {
            double result = ba.getAmount()
                    + (ba.getAmount() * (ba.getInterestRate() / 100.0) * ba.getDurationMonths() / 12.0);

            return roundAmount(result);
        }

        int years = ba.getDurationMonths() / 12;
        int remainingMonths = ba.getDurationMonths() % 12;

        double factor = 1 + (ba.getInterestRate() / 100.0);
        double currentAmount = ba.getAmount();

        for (int year = 1; year <= years; year++) {
            currentAmount *= Math.pow(factor, year);
        }

        if (remainingMonths > 0) {
            double fraction = remainingMonths / 12.0;
            currentAmount *= Math.pow(factor, (years + 1) * fraction);
        }

        return roundAmount(currentAmount);
    }

    private Double roundAmount(Double value) {
        if (value == null) {
            return 0.0;
        }

        return Math.round(value * 100.0) / 100.0;
    }

    private Double calculateInterestRateFromTmm(Double tmm) {
        if (tmm == null || tmm <= 0) {
            throw new IllegalStateException("TMM invalide. Impossible de calculer le taux appliqué.");
        }

        double rate = tmm - 2.0;

        if (rate < 1.0) {
            rate = 1.0;
        }

        return roundAmount(rate);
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

    /*
     * Correction principale:
     * TMM يتسجل وقت إنشاء الحساب، موش مربوط بـ ACTIVE.
     * TmmService هو اللي يجيب TMM الرسمي / cache / fallback حسب الكود الموجود عندك.
     */
    private void applyProductRules(BlockedAccount ba, Integer durationMonths) {
        if (ba == null) {
            throw new IllegalArgumentException("Blocked account is required");
        }

        if (durationMonths == null || durationMonths <= 0) {
            throw new IllegalArgumentException("Duration is required and must be greater than 0");
        }

        if (isShortTerm(durationMonths)) {
            ba.setProductType(BlockedAccountProductType.EPARGNE_FIXE);
            ba.setInterestCalculationMode(InterestCalculationMode.FIXED_SIMPLE);
            ba.setPenaltyRate(0.0);
        } else {
            ba.setProductType(BlockedAccountProductType.COMPTE_BLOQUE_LONG_TERME);
            ba.setInterestCalculationMode(InterestCalculationMode.TMM_COMPOUND);
            ba.setPenaltyRate(LONG_TERM_PENALTY_RATE);
        }

        Double currentTmm = tmmService.getCurrentTmm();
        Double appliedRate = calculateInterestRateFromTmm(currentTmm);

        ba.setBaseTmm(currentTmm);
        ba.setInterestRate(appliedRate);

        System.out.println("[BlockedAccount] Product rules applied");
        System.out.println("[BlockedAccount] baseTmm = " + ba.getBaseTmm());
        System.out.println("[BlockedAccount] interestRate = " + ba.getInterestRate());
        System.out.println("[BlockedAccount] productType = " + ba.getProductType());
        System.out.println("[BlockedAccount] interestCalculationMode = " + ba.getInterestCalculationMode());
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
        ba.setStatus(BlockedAccountStatus.PENDING_PAYMENT);
        ba.setRefundedAmount(null);
        ba.setElapsedYearsAtWithdrawal(null);

        applyProductRules(ba, dto.getDurationMonths());

        BlockedAccount saved = blockedAccountRepository.saveAndFlush(ba);

        notificationService.notifyAdminsInfo(
                "🏦 New blocked account",
                (saved.getUser() != null ? saved.getUser().getName() : "Client")
                        + " created a new blocked account of "
                        + String.format("%.2f", saved.getAmount() != null ? saved.getAmount() : 0.0)
                        + " TND. RIB: " + saved.getRib(),
                "/admin/account-blocked-admin",
                saved.getBlockedAccountId(),
                "BLOCKED_ACCOUNT"
        );

        return toDTO(saved);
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
        ba.setStatus(BlockedAccountStatus.PENDING_PAYMENT);
        ba.setRefundedAmount(null);
        ba.setElapsedYearsAtWithdrawal(null);

        applyProductRules(ba, dto.getDurationMonths());

        BlockedAccount saved = blockedAccountRepository.saveAndFlush(ba);
        return toDTO(saved);
    }

    public List<BlockedAccountResponseDTO> getAll() {
        try {
            closeExpiredBlockedAccounts();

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

        if (ba == null) {
            return null;
        }

        if (ba.getStatus() == BlockedAccountStatus.ACTIVE
                || ba.getStatus() == BlockedAccountStatus.CLOSED
                || ba.getStatus() == BlockedAccountStatus.WITHDRAWN_EARLY) {
            throw new IllegalStateException("This blocked account can no longer be edited");
        }

        ba.setAmount(dto.getAmount());
        ba.setDurationMonths(dto.getDurationMonths());

        LocalDateTime startDate = ba.getStartDate() != null ? ba.getStartDate() : LocalDateTime.now();
        ba.setStartDate(startDate);

        if (dto.getDurationMonths() != null) {
            ba.setEndDate(startDate.plusMonths(dto.getDurationMonths()));
        } else {
            ba.setEndDate(null);
        }

        if (ba.getStatus() == null) {
            ba.setStatus(BlockedAccountStatus.PENDING_PAYMENT);
        }

        if (ba.getRib() == null || ba.getRib().isBlank()) {
            ba.setRib(generateUniqueRib());
        }

        ba.setRefundedAmount(null);
        ba.setElapsedYearsAtWithdrawal(null);

        applyProductRules(ba, dto.getDurationMonths());

        BlockedAccount saved = blockedAccountRepository.saveAndFlush(ba);
        return toDTO(saved);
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
                if (ba.getDurationMonths() == null || ba.getDurationMonths() <= 0) {
                    throw new IllegalStateException("Duration is required before activation");
                }

                /*
                 * وقت activation:
                 * إذا TMM موجود من creation، نخليوه كيف ما هو.
                 * إذا compte قديم وما فيهش TMM، نحسبوه توا.
                 */
                if (ba.getBaseTmm() == null || ba.getInterestRate() == null) {
                    applyProductRules(ba, ba.getDurationMonths());
                } else {
                    if (isShortTerm(ba.getDurationMonths())) {
                        ba.setProductType(BlockedAccountProductType.EPARGNE_FIXE);
                        ba.setInterestCalculationMode(InterestCalculationMode.FIXED_SIMPLE);
                        ba.setPenaltyRate(0.0);
                    } else {
                        ba.setProductType(BlockedAccountProductType.COMPTE_BLOQUE_LONG_TERME);
                        ba.setInterestCalculationMode(InterestCalculationMode.TMM_COMPOUND);
                        ba.setPenaltyRate(LONG_TERM_PENALTY_RATE);
                    }

                    System.out.println("[BlockedAccount] Existing TMM kept");
                    System.out.println("[BlockedAccount] baseTmm = " + ba.getBaseTmm());
                    System.out.println("[BlockedAccount] interestRate = " + ba.getInterestRate());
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
                BlockedAccount saved = blockedAccountRepository.saveAndFlush(ba);
                return toDTO(saved);
            }

            ba.setStatus(status);
            BlockedAccount saved = blockedAccountRepository.saveAndFlush(ba);
            return toDTO(saved);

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
    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public void notifyAdminsForAccountsExpiringInOneMonth() {
        LocalDateTime targetStart = LocalDateTime.now()
                .plusMonths(1)
                .withHour(0)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        LocalDateTime targetEnd = targetStart.plusDays(1);

        List<BlockedAccount> accounts = blockedAccountRepository.findByStatusAndEndDateBetween(
                BlockedAccountStatus.ACTIVE,
                targetStart,
                targetEnd
        );

        for (BlockedAccount account : accounts) {
            notificationService.notifyAdminsInfo(
                    "⏳ Blocked account expires soon",
                    "Blocked account of "
                            + (account.getUser() != null ? account.getUser().getName() : "Client")
                            + " will mature in one month. End date: "
                            + (account.getEndDate() != null ? account.getEndDate().toLocalDate() : "-")
                            + ". Amount: "
                            + String.format("%.2f", account.getAmount() != null ? account.getAmount() : 0.0)
                            + " TND. RIB: "
                            + account.getRib(),
                    "/admin/account-blocked-admin",
                    account.getBlockedAccountId(),
                    "BLOCKED_ACCOUNT_EXPIRING_SOON"
            );
        }
    }

    public Double getCurrentTmmForTest() {
        return tmmService.getCurrentTmm();
    }
}