package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.entities.Repayment;
import tn.esprit.backendmawalni.entities.RepaymentScheduleRow;
import tn.esprit.backendmawalni.repository.RepaymentRepository;
import tn.esprit.backendmawalni.repository.RepaymentScheduleRowRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Daily scheduler (08:00 AM):
 *  1. Payment reminders every day during the 7 days before due date (email + in-app)
 *  2. Penalty alerts every day after due date (in-app daily, email weekly)
 *  3. Payment confirmation when paid today (email + in-app)
 *
 * Uses @Transactional + JOIN FETCH queries to avoid LazyInitializationException.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepaymentReminderScheduler {

    private final RepaymentScheduleRowRepository scheduleRepository;
    private final RepaymentRepository            repaymentRepository;
    private final EmailService                   emailService;
    private final NotificationService            notificationService;
    private final SystemConfigService            configService;

    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void runDailyReminders() {
        LocalDate today  = LocalDate.now();
        LocalDate window = today.plusDays(7);
        log.info("[ReminderScheduler] Running for {}", today);

        // ── 1. Upcoming reminders (due within 7 days) — eager fetch ──────────
        List<RepaymentScheduleRow> upcoming = scheduleRepository.findUpcomingWithUser(today, window);
        for (RepaymentScheduleRow row : upcoming) {
            if (isAlreadyPaid(row)) continue;
            String email  = row.getMicroloan().getUser().getEmail();
            String name   = row.getMicroloan().getUser().getName() != null
                    ? row.getMicroloan().getUser().getName() : "Client";
            Long   userId = row.getMicroloan().getUser().getUserId();
            if (email == null) continue;

            long daysLeft = ChronoUnit.DAYS.between(today, row.getDueDate());
            long loanId   = row.getMicroloan().getLoanId();
            log.info("[Reminder] {} — Loan #{} Month {} due in {} days", email, loanId, row.getMonth(), daysLeft);

            emailService.sendPaymentReminderEmail(email, name, loanId, row.getMonth(),
                    row.getTotal(), row.getDueDate().toString(), (int) daysLeft);
            notificationService.notifyPaymentReminder(userId, loanId, row.getMonth(),
                    row.getTotal(), row.getDueDate().toString(), (int) daysLeft);
        }

        // ── 2. Overdue alerts — eager fetch ───────────────────────────────────
        List<RepaymentScheduleRow> overdue = scheduleRepository.findAllOverdueWithUser(today);
        for (RepaymentScheduleRow row : overdue) {
            if (isAlreadyPaid(row)) continue;
            String email  = row.getMicroloan().getUser().getEmail();
            String name   = row.getMicroloan().getUser().getName() != null
                    ? row.getMicroloan().getUser().getName() : "Client";
            Long   userId = row.getMicroloan().getUser().getUserId();
            if (email == null) continue;

            long daysOverdue   = Math.abs(ChronoUnit.DAYS.between(today, row.getDueDate()));
            long monthsOverdue = Math.max(1, ChronoUnit.MONTHS.between(row.getDueDate(), today));
            double penaltyRate = configService.getDouble(SystemConfigService.MICROLOAN_PENALTY_RATE) / 100.0;
            double penalty     = Math.round(row.getTotal() * penaltyRate * monthsOverdue * 100.0) / 100.0;
            long loanId        = row.getMicroloan().getLoanId();

            // In-app: every day
            notificationService.notifyPaymentOverdue(userId, loanId, row.getMonth(), penalty);
            log.info("[PenaltyNotif] {} — Loan #{} Month {} overdue {} days", email, loanId, row.getMonth(), daysOverdue);

            // Email: every 7 days (day 1, 8, 15, ...)
            if (daysOverdue % 7 == 1) {
                emailService.sendPenaltyAlertEmail(email, name, loanId, row.getMonth(),
                        row.getTotal(), penalty, row.getDueDate().toString());
                log.info("[PenaltyEmail] {} — Loan #{} Month {} — {} TND", email, loanId, row.getMonth(), penalty);
            }
        }

        // ── 3. Payment confirmations (paid today) ─────────────────────────────
        sendPaymentConfirmations(today);
    }

    @Transactional
    public void runNow() { runDailyReminders(); }

    private void sendPaymentConfirmations(LocalDate today) {
        List<Repayment> todayPayments = repaymentRepository.findAll().stream()
                .filter(r -> "PAID".equals(r.getStatus())
                        && r.getRepaymentDate() != null
                        && r.getRepaymentDate().equals(today))
                .toList();

        for (Repayment r : todayPayments) {
            if (r.getLoan() == null || r.getLoan().getUser() == null) continue;
            String email  = r.getLoan().getUser().getEmail();
            String name   = r.getLoan().getUser().getName() != null ? r.getLoan().getUser().getName() : "Client";
            Long   userId = r.getLoan().getUser().getUserId();
            if (email == null) continue;

            long   loanId = r.getLoan().getLoanId();
            int    month  = r.getInstalmentMonth() != null ? r.getInstalmentMonth() : 0;
            double amt    = r.getAmount() != null ? r.getAmount().doubleValue() : 0.0;

            log.info("[PaymentConfirm] {} — Loan #{} Month {}", email, loanId, month);
            emailService.sendPaymentConfirmationEmail(email, name, loanId, month, amt, today.toString());
            notificationService.notifyPaymentConfirmed(userId, loanId, month, amt);
        }
    }

    private boolean isAlreadyPaid(RepaymentScheduleRow row) {
        return repaymentRepository.findByLoan_LoanId(row.getMicroloan().getLoanId())
                .stream()
                .anyMatch(r -> row.getMonth().equals(r.getInstalmentMonth())
                        && ("PAID".equals(r.getStatus()) || "PENDING_VERIFICATION".equals(r.getStatus())));
    }
}
