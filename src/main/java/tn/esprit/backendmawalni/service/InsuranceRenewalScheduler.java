package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.repository.InsuranceRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Daily scheduler that sends insurance renewal reminder emails
 * when a policy is within 30 days of expiry.
 *
 * Sends reminders at: 30, 14, 7, 3, 1 days before expiry.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InsuranceRenewalScheduler {

    private final InsuranceRepository insuranceRepository;
    private final EmailService        emailService;

    // Days before expiry on which to send a reminder
    private static final int[] REMINDER_DAYS = {30, 14, 7, 3, 1};

    /**
     * Runs every day at 09:00 AM.
     */
    @Scheduled(cron = "0 0 9 * * *")
    public void runDailyRenewalReminders() {
        LocalDate today = LocalDate.now();
        log.info("[InsuranceRenewalScheduler] Running for {}", today);

        List<Insurance> activeInsurances = insuranceRepository.findAll().stream()
                .filter(ins -> ins.getStatus() != null
                        && "ACTIVE".equals(ins.getStatus().name())
                        && ins.getEndDate() != null
                        && ins.getEndDate().isAfter(today)
                        && !ins.isRenewalRequested())
                .toList();

        for (Insurance ins : activeInsurances) {
            long daysLeft = ChronoUnit.DAYS.between(today, ins.getEndDate());

            for (int threshold : REMINDER_DAYS) {
                if (daysLeft == threshold) {
                    String email = ins.getUser() != null ? ins.getUser().getEmail() : null;
                    String name  = ins.getUser() != null && ins.getUser().getName() != null
                            ? ins.getUser().getName() : "Client";
                    if (email == null) break;

                    log.info("[InsuranceRenewal] Sending reminder to {} — INS-{} expires in {} days",
                            email, ins.getInsuranceId(), daysLeft);

                    emailService.sendInsuranceRenewalReminderEmail(
                            email, name,
                            ins.getInsuranceId(),
                            ins.getType(),
                            ins.getEndDate().toString(),
                            ins.getCoverageAmount(),
                            (int) daysLeft
                    );
                    break;
                }
            }
        }
    }

    /**
     * Manual trigger for testing — POST /api/insurances/test-renewal-reminders
     */
    public void runNow() {
        runDailyRenewalReminders();
    }
}
