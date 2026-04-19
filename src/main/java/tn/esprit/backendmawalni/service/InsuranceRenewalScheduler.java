package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.entities.enums.InsuranceStatus;
import tn.esprit.backendmawalni.repository.InsuranceRepository;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Daily scheduler (09:00):
 *  1. Bulk-expire all ACTIVE policies whose endDate < today (direct JPQL UPDATE)
 *  2. Send renewal reminders at 30, 7, 1 days before expiry
 *  3. Send daily in-app notification + weekly email for expired policies
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InsuranceRenewalScheduler {

    private final InsuranceRepository insuranceRepository;
    private final InsuranceService    insuranceService;
    private final EmailService        emailService;
    private final NotificationService notificationService;

    private static final int[] REMINDER_DAYS = {30, 7, 1};

    @Scheduled(cron = "0 0 9 * * *")
    @Transactional
    public void runDailyRenewalReminders() {
        LocalDate today = LocalDate.now();
        log.info("[InsuranceRenewalScheduler] Running for {}", today);

        // ── Step 1: Bulk-expire overdue policies via direct JPQL UPDATE ───────
        int expired = insuranceService.expireOverduePolicies();
        log.info("[InsuranceRenewalScheduler] {} policies expired", expired);

        // ── Step 2: Process all ACTIVE + EXPIRED policies for notifications ───
        List<Insurance> all = insuranceRepository.findAll().stream()
                .filter(ins -> ins.getStatus() != null && ins.getEndDate() != null
                        && (ins.getStatus() == InsuranceStatus.ACTIVE
                            || ins.getStatus() == InsuranceStatus.EXPIRED))
                .toList();

        for (Insurance ins : all) {
            String email  = ins.getUser() != null ? ins.getUser().getEmail() : null;
            String name   = ins.getUser() != null && ins.getUser().getName() != null
                    ? ins.getUser().getName() : "Client";
            Long   userId = ins.getUser() != null ? ins.getUser().getUserId() : null;
            if (email == null) continue;

            long daysLeft = ChronoUnit.DAYS.between(today, ins.getEndDate());

            if (ins.getStatus() == InsuranceStatus.EXPIRED) {
                // ── Expired: daily notification + weekly email ────────────────
                long daysExpired = Math.abs(daysLeft);
                log.info("[InsuranceExpired] {} — INS-{} expired {} days ago", email, ins.getInsuranceId(), daysExpired);

                if (userId != null) {
                    try {
                        var saved = notificationService.send(userId,
                                tn.esprit.backendmawalni.entities.Notification.NotificationType.INSURANCE_RENEWAL_REMINDER,
                                "⚠️ Insurance expired",
                                "Your insurance policy INS-" + String.format("%06d", ins.getInsuranceId()) +
                                " expired " + daysExpired + " day(s) ago. Please request renewal.",
                                "/client/insurances",
                                ins.getInsuranceId(), "INSURANCE");
                        log.info("[InsuranceExpired] Notification saved — id={}", saved != null ? saved.getNotificationId() : "null");
                    } catch (Exception e) {
                        log.error("[InsuranceExpired] Notification failed: {}", e.getMessage());
                    }
                }

                if (daysExpired % 7 == 1) {
                    emailService.sendInsuranceRenewalReminderEmail(
                            email, name, ins.getInsuranceId(), ins.getType(),
                            ins.getEndDate().toString(), ins.getCoverageAmount(), -(int) daysExpired);
                }

            } else if (ins.getStatus() == InsuranceStatus.ACTIVE && !ins.isRenewalRequested()) {
                // ── Before expiry: send at 30, 7, 1 days ─────────────────────
                for (int threshold : REMINDER_DAYS) {
                    if (daysLeft == threshold) {
                        log.info("[InsuranceRenewal] {} — INS-{} expires in {} days", email, ins.getInsuranceId(), daysLeft);
                        emailService.sendInsuranceRenewalReminderEmail(
                                email, name, ins.getInsuranceId(), ins.getType(),
                                ins.getEndDate().toString(), ins.getCoverageAmount(), (int) daysLeft);
                        if (userId != null) {
                            notificationService.notifyInsuranceRenewalReminder(
                                    userId, ins.getInsuranceId(), ins.getEndDate().toString(), (int) daysLeft);
                        }
                        break;
                    }
                }
            }
        }
    }

    public void runNow() { runDailyRenewalReminders(); }
}
