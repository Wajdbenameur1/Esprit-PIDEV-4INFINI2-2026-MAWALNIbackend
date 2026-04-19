package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.entities.Microloan;
import tn.esprit.backendmawalni.entities.RepaymentScheduleRow;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import tn.esprit.backendmawalni.repository.InsuranceRepository;
import tn.esprit.backendmawalni.repository.MicroloanRepository;
import tn.esprit.backendmawalni.repository.RepaymentScheduleRowRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.time.LocalDate;
import java.util.*;

/**
 * GET /api/calendar/events?filter=all|microloan|insurance
 *
 * Returns calendar events for the authenticated client:
 *  - microloan: repayment due dates from repayment_schedule_row
 *  - insurance: insurance end dates from insurance
 *  - all: both combined
 */
@RestController
@RequestMapping("/api/calendar")
@RequiredArgsConstructor
public class CalendarController {

    private final UserRepository                 userRepository;
    private final MicroloanRepository            microloanRepository;
    private final RepaymentScheduleRowRepository scheduleRepository;
    private final InsuranceRepository            insuranceRepository;

    @GetMapping("/events")
    public ResponseEntity<?> getEvents(
            @RequestParam(defaultValue = "all") String filter,
            @RequestParam(required = false) Long loanId,
            @RequestParam(required = false) Long insuranceId) {

        String email = currentEmail();
        if (email == null) return ResponseEntity.status(401).build();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Map<String, Object>> events = new ArrayList<>();

        // ── Repayment events ──────────────────────────────────────────────────
        if ("all".equals(filter) || "microloan".equals(filter)) {
            List<Microloan> loans = microloanRepository.findByUserAndStatus(user, LoanStatus.DISBURSED);
            for (Microloan loan : loans) {
                // If a specific loanId is requested, skip others
                if (loanId != null && !loan.getLoanId().equals(loanId)) continue;

                List<RepaymentScheduleRow> rows = scheduleRepository.findByMicroloanOrderByMonthAsc(loan);
                for (RepaymentScheduleRow row : rows) {
                    if (row.getDueDate() == null) continue;
                    boolean overdue = row.getDueDate().isBefore(LocalDate.now());
                    Map<String, Object> ev = new LinkedHashMap<>();
                    ev.put("date",    row.getDueDate().toString());
                    ev.put("label",   "Loan #" + loan.getLoanId() + " — Month " + row.getMonth());
                    ev.put("type",    overdue ? "overdue" : "repayment");
                    ev.put("amount",  row.getTotal());
                    ev.put("loanId",  loan.getLoanId());
                    ev.put("month",   row.getMonth());
                    ev.put("link",    "/client/microloans/" + loan.getLoanId() + "/plan");
                    events.add(ev);
                }
            }
        }

        // ── Insurance events ──────────────────────────────────────────────────
        if ("all".equals(filter) || "insurance".equals(filter)) {
            List<Insurance> insurances = insuranceRepository.findByUser(user);
            for (Insurance ins : insurances) {
                // If a specific insuranceId is requested, skip others
                if (insuranceId != null && !ins.getInsuranceId().equals(insuranceId)) continue;
                if (ins.getEndDate() == null) continue;

                Map<String, Object> ev = new LinkedHashMap<>();
                ev.put("date",        ins.getEndDate().toString());
                ev.put("label",       "Insurance INS-" + String.format("%06d", ins.getInsuranceId()) + " expires");
                ev.put("type",        "insurance");
                ev.put("insuranceId", ins.getInsuranceId());
                ev.put("link",        "/client/insurances");
                events.add(ev);
            }
        }

        // Sort by date
        events.sort(Comparator.comparing(e -> (String) e.get("date")));

        return ResponseEntity.ok(events);
    }

    private String currentEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) return null;
        return auth.getName();
    }
}
