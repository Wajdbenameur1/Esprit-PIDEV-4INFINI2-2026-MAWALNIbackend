package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.entities.RepaymentScheduleRow;
import tn.esprit.backendmawalni.repository.RepaymentRepository;
import tn.esprit.backendmawalni.repository.RepaymentScheduleRowRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Daily job that:
 *  1. Detects overdue instalments (dueDate < today, not yet paid).
 *  2. Applies a penalty of 1% of the instalment total per month of delay.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PenaltySchedulerService {

    private final RepaymentScheduleRowRepository scheduleRepository;
    private final RepaymentRepository            repaymentRepository;
    private final SystemConfigService            configService;

    /**
     * Runs every day at 01:00 AM.
     * Recalculates penalty for every overdue instalment that has not been paid.
     */
    @Scheduled(cron = "0 0 1 * * *")
    @Transactional
    public void applyPenalties() {
        LocalDate today = LocalDate.now();
        List<RepaymentScheduleRow> overdueRows = scheduleRepository.findAllOverdue(today);

        if (overdueRows.isEmpty()) return;

        // Collect all paid instalment months per loan to skip already-paid rows
        for (RepaymentScheduleRow row : overdueRows) {
            Long loanId = row.getMicroloan().getLoanId();

            // Check if this instalment is already paid
            boolean alreadyPaid = repaymentRepository
                    .findByLoan_LoanId(loanId).stream()
                    .anyMatch(r -> row.getMonth().equals(r.getInstalmentMonth())
                            && ("PAID".equals(r.getStatus()) || "PENDING_VERIFICATION".equals(r.getStatus())));

            if (alreadyPaid) {
                // Clear penalty if it was paid
                if (row.getPenaltyAmount() != null && row.getPenaltyAmount() > 0) {
                    row.setPenaltyAmount(0.0);
                    scheduleRepository.save(row);
                }
                continue;
            }

            // Calculate months overdue (at least 1)
            long monthsOverdue = Math.max(1, ChronoUnit.MONTHS.between(row.getDueDate(), today));
            double penaltyRate = configService.getDouble(SystemConfigService.MICROLOAN_PENALTY_RATE) / 100.0;
            double penalty = Math.round(row.getTotal() * penaltyRate * monthsOverdue * 100.0) / 100.0;

            if (penalty != (row.getPenaltyAmount() != null ? row.getPenaltyAmount() : 0.0)) {
                row.setPenaltyAmount(penalty);
                scheduleRepository.save(row);
                log.info("[Penalty] Loan #{} Month {} — {} months overdue — penalty: {} TND",
                        loanId, row.getMonth(), monthsOverdue, penalty);
            }
        }
    }
}
