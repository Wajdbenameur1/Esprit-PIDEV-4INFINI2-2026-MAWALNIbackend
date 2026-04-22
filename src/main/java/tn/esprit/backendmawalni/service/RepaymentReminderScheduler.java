package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.RepaymentScheduleRow;
import tn.esprit.backendmawalni.repository.RepaymentRepository;
import tn.esprit.backendmawalni.repository.RepaymentScheduleRowRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Daily scheduler that:
 *  1. Sends a payment reminder email every day during the 7 days before due date.
 *  2. Sends a penalty alert email for every overdue unpaid instalment.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepaymentReminderScheduler {

    private final RepaymentScheduleRowRepository scheduleRepository;
    private final RepaymentRepository            repaymentRepository;
    private final EmailService                   emailService;

    private static final double PENALTY_RATE = 0.0125; // 1.25% per month

    /**
     * Runs every day at 08:00 AM.
     */
    @Scheduled(cron = "0 0 8 * * *")
    public void runDailyReminders() {
        LocalDate today = LocalDate.now();
        log.info("[ReminderScheduler] Running daily reminders for {}", today);

        // ── 1. Payment reminders (7 days before due date) ────────────────────
        for (int daysAhead = 1; daysAhead <= 7; daysAhead++) {
            LocalDate targetDate = today.plusDays(daysAhead);
            List<RepaymentScheduleRow> upcoming = scheduleRepository.findByDueDate(targetDate);

            for (RepaymentScheduleRow row : upcoming) {
                if (isAlreadyPaid(row)) continue;

                String email = getUserEmail(row);
                String name  = getUserName(row);
                if (email == null) continue;

                long loanId = row.getMicroloan().getLoanId();
                log.info("[Reminder] Sending reminder to {} — Loan #{} Month {} due in {} days",
                        email, loanId, row.getMonth(), daysAhead);

                emailService.sendPaymentReminderEmail(
                        email, name, loanId, row.getMonth(),
                        row.getTotal(), row.getDueDate().toString(), daysAhead);
            }
        }

        // ── 2. Penalty alerts (overdue unpaid instalments) ────────────────────
        List<RepaymentScheduleRow> overdueRows = scheduleRepository.findAllOverdue(today);

        for (RepaymentScheduleRow row : overdueRows) {
            if (isAlreadyPaid(row)) continue;

            String email = getUserEmail(row);
            String name  = getUserName(row);
            if (email == null) continue;

            long monthsOverdue = Math.max(1, ChronoUnit.MONTHS.between(row.getDueDate(), today));
            double penalty = Math.round(row.getTotal() * PENALTY_RATE * monthsOverdue * 100.0) / 100.0;

            long loanId = row.getMicroloan().getLoanId();
            log.info("[PenaltyAlert] Sending alert to {} — Loan #{} Month {} overdue {} months — penalty: {} TND",
                    email, loanId, row.getMonth(), monthsOverdue, penalty);

            emailService.sendPenaltyAlertEmail(
                    email, name, loanId, row.getMonth(),
                    row.getTotal(), penalty, row.getDueDate().toString());
        }
    }

    private boolean isAlreadyPaid(RepaymentScheduleRow row) {
        return repaymentRepository.findByLoan_LoanId(row.getMicroloan().getLoanId())
                .stream()
                .anyMatch(r -> row.getMonth().equals(r.getInstalmentMonth())
                        && ("PAID".equals(r.getStatus()) || "PENDING_VERIFICATION".equals(r.getStatus())));
    }

    private String getUserEmail(RepaymentScheduleRow row) {
        if (row.getMicroloan() == null || row.getMicroloan().getUser() == null) return null;
        return row.getMicroloan().getUser().getEmail();
    }

    private String getUserName(RepaymentScheduleRow row) {
        if (row.getMicroloan() == null || row.getMicroloan().getUser() == null) return "Client";
        String name = row.getMicroloan().getUser().getName();
        return name != null ? name : "Client";
    }
}
