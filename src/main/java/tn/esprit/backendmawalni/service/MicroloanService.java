// tn.esprit.backendmawalni.service/MicroloanService.java
package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.MicroloanRequestDTO;
import tn.esprit.backendmawalni.dto.MicroloanResponseDTO;
import tn.esprit.backendmawalni.dto.RepaymentScheduleRowDTO;
import tn.esprit.backendmawalni.dto.SaveRepaymentPlanDTO;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.entities.Microloan;
import tn.esprit.backendmawalni.entities.Project;
import tn.esprit.backendmawalni.entities.RepaymentScheduleRow;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;
import tn.esprit.backendmawalni.repository.InsuranceRepository;
import tn.esprit.backendmawalni.repository.MicroloanRepository;
import tn.esprit.backendmawalni.repository.ProjectRepository;
import tn.esprit.backendmawalni.repository.RepaymentScheduleRowRepository;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.SystemConfigService;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MicroloanService {

    private final MicroloanRepository microloanRepository;
    private final UserRepository userRepository;
    private final InsuranceRepository insuranceRepository;
    private final ProjectRepository projectRepository;
    private final RepaymentScheduleRowRepository scheduleRepository;
    private final NotificationService notificationService;
    private final tn.esprit.backendmawalni.repository.RepaymentRepository repaymentRepository;
    private final SystemConfigService systemConfigService;

    // ── GET ALL ───────────────────────────────────────────────────────────────
    public List<MicroloanResponseDTO> getAll() {
        return microloanRepository.findAll().stream()
                .map(this::toResponseDto).collect(Collectors.toList());
    }

    // ── GET BY USER EMAIL ─────────────────────────────────────────────────────
    public List<MicroloanResponseDTO> getByUserEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));
        return microloanRepository.findByUser(user).stream()
                .map(this::toResponseDto).collect(Collectors.toList());
    }

    /**
     * Returns true if the client has a DISBURSED loan whose end date
     * (requestDate + durationMonths) was more than 1 month ago AND
     * still has unpaid instalments.
     */
    public boolean isOverdueLocked(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) return false;

        java.time.LocalDate cutoff = java.time.LocalDate.now().minusMonths(1);

        return microloanRepository.findByUser(user).stream()
            .filter(loan -> loan.getStatus() == LoanStatus.DISBURSED)
            .filter(loan -> loan.getRequestDate() != null && loan.getDurationMonths() != null)
            .filter(loan -> {
                java.time.LocalDate endDate = loan.getRequestDate().plusMonths(loan.getDurationMonths());
                return endDate.isBefore(cutoff); // ended more than 1 month ago
            })
            .anyMatch(loan -> {
                // Check if any instalment is still unpaid
                java.util.Set<Integer> paidMonths = repaymentRepository
                    .findByLoan_LoanId(loan.getLoanId()).stream()
                    .filter(r -> "PAID".equals(r.getStatus()))
                    .map(r -> r.getInstalmentMonth())
                    .collect(java.util.stream.Collectors.toSet());
                long totalMonths = loan.getDurationMonths();
                return paidMonths.size() < totalMonths;
            });
    }

    // ── GET ONE ───────────────────────────────────────────────────────────────
    public MicroloanResponseDTO getById(Long id) {
        return microloanRepository.findById(id)
                .map(this::toResponseDto)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 1 — Client submits request
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO submitRequest(MicroloanRequestDTO dto, String userEmail) {

        if (dto.getAmount() == null || dto.getAmount() < 200)
            throw new IllegalArgumentException("Minimum amount is 200 TND.");

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found: " + userEmail));

        // Note: borrowing capacity check is deferred to admin approval
        // (admin chooses duration, so max amount cannot be validated at submission time)

        Microloan loan = new Microloan();
        loan.setAmount(dto.getAmount());
        loan.setDurationMonths(null);   // set by admin at approval
        loan.setRequestDate(LocalDate.now());
        loan.setStatus(LoanStatus.PENDING);
        loan.setInterestRate(null);
        loan.setRepaymentMethod(null);
        loan.setUser(user);

        if (dto.getProjectId() != null && dto.getProjectId() > 0) {
            Project project = projectRepository.findById(dto.getProjectId())
                    .orElseThrow(() -> new RuntimeException("Project not found with id: " + dto.getProjectId()));

            if (project.getUser() == null || !project.getUser().getUserId().equals(user.getUserId())) {
                throw new IllegalArgumentException("This project does not belong to you.");
            }

            loan.setProject(project);
            System.out.println("✅ Project ID " + dto.getProjectId() + " successfully linked to microloan for user " + userEmail);
        }

        Microloan saved = microloanRepository.save(loan);

        // ── Notify all admins via WebSocket ───────────────────────────────────
        notificationService.notifyAdminMicroloanSubmitted(
                saved.getLoanId(),
                user.getName() != null ? user.getName() : userEmail,
                dto.getAmount());

        return toResponseDto(saved);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // CLIENT — Update own microloan (only if PENDING)
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO updateMyLoan(Long id, MicroloanRequestDTO dto, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found: " + userEmail));

        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        // Verify the loan belongs to this user
        if (!loan.getUser().getUserId().equals(user.getUserId()))
            throw new IllegalArgumentException("This loan does not belong to you.");

        // Modification only allowed if PENDING
        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException(
                    "This loan cannot be modified. Only PENDING loans can be edited. Current status: " + loan.getStatus());

        if (dto.getAmount() != null && dto.getAmount() <= 0)
            throw new IllegalArgumentException("Amount must be greater than zero.");

        // Borrowing capacity check
        if (user.getSalary() != null && user.getSalary() > 0 && dto.getAmount() != null) {
            int duration = dto.getDurationMonths() != null ? dto.getDurationMonths() : loan.getDurationMonths();
            double maxAmount = user.getSalary() * 0.4 * duration;
            if (dto.getAmount() > maxAmount) {
                throw new IllegalArgumentException(
                        String.format("Amount %.2f exceeds your borrowing capacity of %.2f TND.",
                                dto.getAmount(), maxAmount));
            }
        }

        // Only amount is editable by client (duration is set by admin at approval)
        if (dto.getAmount() != null)         loan.setAmount(dto.getAmount());

        return toResponseDto(microloanRepository.save(loan));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // CLIENT — Delete own microloan (only if PENDING)
    // ══════════════════════════════════════════════════════════════════════════
    public void deleteMyLoan(Long id, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found: " + userEmail));

        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        // Verify the loan belongs to this user
        if (!loan.getUser().getUserId().equals(user.getUserId()))
            throw new IllegalArgumentException("This loan does not belong to you.");

        // Deletion only allowed if PENDING
        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException(
                    "This loan cannot be deleted. Only PENDING loans can be cancelled. Current status: " + loan.getStatus());

        microloanRepository.deleteById(id);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 2a — Admin APPROVES loan
    //   mdtRate        : current MDT value entered by admin (e.g. 8.0 %)
    //   finalRate      : MDT + 8% (first loan) OR MDT + 3% (subsequent loan)
    //   durationMonths : repayment period chosen by admin
    //
    //   MULTI-LOAN RULE:
    //   - If user already has DISBURSED loans, spread = 3% (loyalty rate)
    //   - Total of all active loans (APPROVED + DISBURSED) + this loan
    //     must not exceed borrowing capacity = salary * 0.4 * durationMonths
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO approveLoan(Long id, Double mdtRate, Integer durationMonths) {
        if (mdtRate == null || mdtRate < 0)
            throw new IllegalArgumentException("MDT rate must be >= 0.");
        if (durationMonths == null || durationMonths <= 0)
            throw new IllegalArgumentException("Duration must be greater than zero.");

        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException("Only PENDING loans can be approved. Current: " + loan.getStatus());

        User user = loan.getUser();

        // ── Check existing active loans ───────────────────────────────────────
        List<Microloan> disbursedLoans = microloanRepository.findByUserAndStatus(user, LoanStatus.DISBURSED);
        List<Microloan> approvedLoans  = microloanRepository.findByUserAndStatus(user, LoanStatus.APPROVED);

        boolean hasExistingLoan = !disbursedLoans.isEmpty();

        // Sum of all currently active loan amounts (excluding this one)
        double existingTotal = disbursedLoans.stream().mapToDouble(Microloan::getAmount).sum()
                             + approvedLoans.stream().mapToDouble(Microloan::getAmount).sum();

        // Borrowing capacity for this duration
        double salary = user.getSalary() != null ? user.getSalary() : 0;
        double borrowingCapacity = salary * 0.4 * durationMonths;

        // Validate total does not exceed capacity (only if salary is set)
        if (salary > 0 && borrowingCapacity > 0) {
            double totalAfterApproval = existingTotal + loan.getAmount();
            if (totalAfterApproval > borrowingCapacity) {
                throw new IllegalArgumentException(String.format(
                    "Cannot approve: total active loans (%.2f TND) + this loan (%.2f TND) = %.2f TND " +
                    "exceeds borrowing capacity of %.2f TND (salary %.2f × 40%% × %d months).",
                    existingTotal, loan.getAmount(), totalAfterApproval, borrowingCapacity,
                    salary, durationMonths));
            }
        }

        // ── Apply spread: 3% if client already has a DISBURSED loan, else 8% ──
        double spread    = hasExistingLoan ? 3.0 : 8.0;
        double finalRate = Math.round((mdtRate + spread) * 100.0) / 100.0;

        loan.setStatus(LoanStatus.APPROVED);
        loan.setInterestRate(finalRate);
        loan.setDurationMonths(durationMonths);

        MicroloanResponseDTO result = toResponseDto(microloanRepository.save(loan));

        // ── Notify client via WebSocket ───────────────────────────────────────
        if (user != null) {
            notificationService.notifyMicroloanApproved(user.getUserId(), id);
        }

        return result;
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 2b — Admin REJECTS
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO rejectLoan(Long id) {
        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        if (loan.getStatus() != LoanStatus.PENDING)
            throw new IllegalStateException("Only PENDING loans can be rejected.");

        loan.setStatus(LoanStatus.REJECTED);
        MicroloanResponseDTO result = toResponseDto(microloanRepository.save(loan));

        // ── Notify client via WebSocket ───────────────────────────────────────
        if (loan.getUser() != null) {
            notificationService.notifyMicroloanRejected(loan.getUser().getUserId(), id, null);
        }

        return result;
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PHASE 3 — Client confirms repayment plan + insurance
    // ══════════════════════════════════════════════════════════════════════════
    public MicroloanResponseDTO confirmPlan(Long id, MicroloanRequestDTO dto) {
        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + id));

        if (loan.getStatus() != LoanStatus.APPROVED)
            throw new IllegalStateException("Loan must be APPROVED to confirm plan.");

        if (dto.getRepaymentMethod() != null)
            loan.setRepaymentMethod(dto.getRepaymentMethod());

        if (dto.getInsuranceId() != null) {
            Insurance insurance = insuranceRepository.findById(dto.getInsuranceId())
                    .orElseThrow(() -> new RuntimeException("Insurance not found: " + dto.getInsuranceId()));
            loan.setInsurance(insurance);
            insurance.setMicroloan(loan);
        }

        loan.setStatus(LoanStatus.DISBURSED);
        return toResponseDto(microloanRepository.save(loan));
    }

    // ══════════════════════════════════════════════════════════════════════════
    // REPAYMENT PLAN — Save the full amortisation schedule to DB
    //   Called by Angular immediately after confirmPlan succeeds.
    //   Idempotent: replaces any previously saved plan for the same loan.
    // ══════════════════════════════════════════════════════════════════════════
    @Transactional
    public List<RepaymentScheduleRowDTO> saveRepaymentPlan(Long loanId,
                                                           SaveRepaymentPlanDTO dto) {
        Microloan loan = microloanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + loanId));

        if (dto.getRows() == null || dto.getRows().isEmpty())
            throw new IllegalArgumentException("Repayment plan rows must not be empty.");

        // Delete previous plan if any (idempotent)
        scheduleRepository.deleteByMicroloan(loan);

        List<RepaymentScheduleRow> rows = dto.getRows().stream().map(r -> {
            RepaymentScheduleRow row = new RepaymentScheduleRow();
            row.setMicroloan(loan);
            row.setMonth(r.getMonth());
            row.setPrincipal(r.getPrincipal());
            row.setInterest(r.getInterest());
            row.setInsurancePremium(r.getInsurancePremium() != null ? r.getInsurancePremium() : 0.0);
            row.setTotal(r.getTotal());
            row.setBalance(r.getBalance());
            row.setPenaltyAmount(0.0);
            // Due date = disbursement date + month number
            java.time.LocalDate base = loan.getRequestDate() != null
                    ? loan.getRequestDate() : java.time.LocalDate.now();
            row.setDueDate(base.plusMonths(r.getMonth()));
            return row;
        }).collect(Collectors.toList());

        List<RepaymentScheduleRow> saved = scheduleRepository.saveAll(rows);
        return saved.stream().map(this::toScheduleDto).collect(Collectors.toList());
    }

    // ── GET repayment plan from DB ────────────────────────────────────────────
    public List<RepaymentScheduleRowDTO> getRepaymentPlan(Long loanId) {
        Microloan loan = microloanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + loanId));

        return scheduleRepository.findByMicroloanOrderByMonthAsc(loan)
                .stream().map(this::toScheduleDto).collect(Collectors.toList());
    }

    // ── GET payment info for a specific instalment (with real-time penalty) ──
    public java.util.Map<String, Object> getInstalmentPaymentInfo(Long loanId, int month) {
        Microloan loan = microloanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + loanId));

        RepaymentScheduleRow row = scheduleRepository.findByMicroloanOrderByMonthAsc(loan)
                .stream().filter(r -> r.getMonth() == month).findFirst()
                .orElseThrow(() -> new RuntimeException("Instalment not found: month " + month));

        // Real-time penalty calculation
        double penalty = 0.0;
        boolean overdue = false;
        if (row.getDueDate() != null && java.time.LocalDate.now().isAfter(row.getDueDate())) {
            overdue = true;
            long monthsOverdue = Math.max(1,
                    java.time.temporal.ChronoUnit.MONTHS.between(row.getDueDate(), java.time.LocalDate.now()));
            penalty = Math.round(row.getTotal() * (systemConfigService.getDouble(SystemConfigService.MICROLOAN_PENALTY_RATE) / 100.0) * monthsOverdue * 100.0) / 100.0;
            // Use backend stored penalty if larger (scheduler may have set it)
            penalty = Math.max(penalty, row.getPenaltyAmount() != null ? row.getPenaltyAmount() : 0.0);
        }

        double cancellationCharge = row.getCancellationPenaltyCharge() != null ? row.getCancellationPenaltyCharge() : 0.0;
        double total = Math.round((row.getTotal() + penalty + cancellationCharge) * 100.0) / 100.0;

        java.util.Map<String, Object> info = new java.util.LinkedHashMap<>();
        info.put("loanId",                   loanId);
        info.put("month",                    month);
        info.put("principal",                row.getPrincipal());
        info.put("interest",                 row.getInterest());
        info.put("insurancePremium",         row.getInsurancePremium() != null ? row.getInsurancePremium() : 0.0);
        info.put("cancellationPenaltyCharge", cancellationCharge);
        info.put("baseAmount",               row.getTotal());
        info.put("penalty",                  penalty);
        info.put("total",                    total);
        info.put("balance",                  row.getBalance());
        info.put("dueDate",                  row.getDueDate() != null ? row.getDueDate().toString() : "");
        info.put("overdue",                  overdue);
        return info;
    }

    // ── GET recommended repayment plans with profile-based success probability ──
    public java.util.List<java.util.Map<String, Object>> getRecommendedPlans(Long loanId) {
        Microloan loan = microloanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + loanId));

        double salary     = loan.getUser() != null && loan.getUser().getSalary() != null
                            ? loan.getUser().getSalary() : 0;
        double amount     = loan.getAmount();
        double rate       = loan.getInterestRate() / 100.0 / 12.0;
        int    n          = loan.getDurationMonths();
        double maxMonthly = salary * 0.4;

        // Calculate monthly payment for CONSTANT_ANNUITY
        double annuityPayment = rate > 0 ? amount * rate / (1 - Math.pow(1 + rate, -n)) : amount / n;
        double debtRatio      = salary > 0 ? annuityPayment / salary : 1.0;

        java.util.List<java.util.Map<String, Object>> plans = new java.util.ArrayList<>();

        // 1. CONSTANT_ANNUITY
        double totalInterestAnnuity = r2(annuityPayment * n - amount);
        int successAnnuity = calcSuccess(debtRatio, salary, amount, "CONSTANT_ANNUITY");
        plans.add(buildPlan("CONSTANT_ANNUITY", "Constant Annuities",
                "Fixed monthly payment throughout the entire duration. Easy to budget.",
                java.util.List.of("Predictable fixed payment", "Easy to plan your budget", "Most common choice"),
                r2(annuityPayment), totalInterestAnnuity, r2(amount + totalInterestAnnuity),
                successAnnuity, annuityPayment <= maxMonthly ? "RECOMMENDED" : "POSSIBLE"));

        // 2. CONSTANT_PRINCIPAL
        double firstPayment = r2(amount / n + amount * rate);
        double lastPayment  = r2(amount / n + (amount / n) * rate);
        double totalInterestCP = r2(amount * rate * (n + 1) / 2.0);
        int successCP = calcSuccess(firstPayment / (salary > 0 ? salary : 1), salary, amount, "CONSTANT_PRINCIPAL");
        plans.add(buildPlan("CONSTANT_PRINCIPAL", "Constant Principal",
                "Fixed principal each month, decreasing total payment over time. Pay less interest overall.",
                java.util.List.of("Lower total interest cost", "Payments decrease over time", "Good if income may grow"),
                firstPayment, totalInterestCP, r2(amount + totalInterestCP),
                successCP, totalInterestCP < totalInterestAnnuity ? "RECOMMENDED" : "POSSIBLE"));

        // 3. IN_FINE
        double monthlyInterestInFine = r2(amount * rate);
        double totalInterestInFine   = r2(monthlyInterestInFine * n);
        int successInFine = calcSuccess(monthlyInterestInFine / (salary > 0 ? salary : 1), salary, amount, "IN_FINE");
        plans.add(buildPlan("IN_FINE", "In Fine (Bullet)",
                "Pay only interest monthly, then the full principal at the last instalment.",
                java.util.List.of("Very low monthly payments", "Ideal if you expect a lump sum", "Higher total interest"),
                monthlyInterestInFine, totalInterestInFine, r2(amount + totalInterestInFine),
                successInFine, "ADVANCED"));

        // 4. DEFERRED
        double deferredPayment = r2(amount * rate / (1 - Math.pow(1 + rate, -(n - 3))));
        double totalInterestDeferred = r2(amount * rate * 3 + deferredPayment * (n - 3) - amount);
        int successDeferred = calcSuccess(deferredPayment / (salary > 0 ? salary : 1), salary, amount, "DEFERRED");
        plans.add(buildPlan("DEFERRED", "Deferred Repayment",
                "No repayment during a grace period (3 months), then standard schedule resumes.",
                java.util.List.of("3-month grace period", "Time to stabilize finances", "Slightly higher total cost"),
                deferredPayment, totalInterestDeferred, r2(amount + totalInterestDeferred),
                successDeferred, "POSSIBLE"));

        // 5. EARLY_REPAYMENT
        int successEarly = Math.min(95, successAnnuity + 5);
        plans.add(buildPlan("EARLY_REPAYMENT", "Early Repayment",
                "Standard annuity schedule with the option to partially or fully repay early without penalty.",
                java.util.List.of("Flexibility to repay early", "No early repayment penalty", "Save on interest if you repay early"),
                r2(annuityPayment), totalInterestAnnuity, r2(amount + totalInterestAnnuity),
                successEarly, "FLEXIBLE"));

        // Sort by success probability descending
        plans.sort((a, b) -> Integer.compare((int) b.get("successProbability"), (int) a.get("successProbability")));
        return plans;
    }

    private int calcSuccess(double debtRatio, double salary, double amount, String method) {
        int base = 70;
        // Debt ratio impact
        if (debtRatio < 0.25) base += 20;
        else if (debtRatio < 0.35) base += 10;
        else if (debtRatio > 0.45) base -= 15;
        // Salary level
        if (salary > 3000) base += 5;
        else if (salary < 1000) base -= 10;
        // Amount vs salary ratio
        double amountRatio = salary > 0 ? amount / (salary * 12) : 2;
        if (amountRatio < 1) base += 5;
        else if (amountRatio > 3) base -= 10;
        // Method bonus
        if ("CONSTANT_ANNUITY".equals(method) || "EARLY_REPAYMENT".equals(method)) base += 3;
        if ("IN_FINE".equals(method)) base -= 5;
        return Math.max(30, Math.min(98, base));
    }

    private java.util.Map<String, Object> buildPlan(String method, String name, String description,
                                                      java.util.List<String> advantages,
                                                      double monthlyPayment, double totalInterest,
                                                      double totalCost, int successProbability, String tag) {
        java.util.Map<String, Object> plan = new java.util.LinkedHashMap<>();
        plan.put("method",              method);
        plan.put("name",                name);
        plan.put("description",         description);
        plan.put("advantages",          advantages);
        plan.put("monthlyPayment",      monthlyPayment);
        plan.put("totalInterest",       totalInterest);
        plan.put("totalCost",           totalCost);
        plan.put("successProbability",  successProbability);
        plan.put("tag",                 tag);
        return plan;
    }
    public List<RepaymentScheduleRowDTO> calculateSchedule(Long loanId, String repaymentMethod) {
        return calculateSchedule(loanId, repaymentMethod, null);
    }

    public List<RepaymentScheduleRowDTO> calculateSchedule(Long loanId, String repaymentMethod,
                                                            Double insurancePremiumOverride) {
        Microloan loan = microloanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + loanId));

        double C = loan.getAmount();
        double i = loan.getInterestRate() / 100.0 / 12.0;
        int    n = loan.getDurationMonths();
        java.time.LocalDate startDate = loan.getRequestDate() != null ? loan.getRequestDate() : java.time.LocalDate.now();

        // Use override if provided, otherwise fall back to linked insurance, then 0
        double insMonthly;
        if (insurancePremiumOverride != null) {
            insMonthly = insurancePremiumOverride;
        } else {
            insMonthly = loan.getInsurance() != null && loan.getInsurance().getPremium() != null
                    ? loan.getInsurance().getPremium() : 0.0;
        }

        java.util.List<RepaymentScheduleRowDTO> rows = new java.util.ArrayList<>();
        double balance = C;

        if ("CONSTANT_ANNUITY".equals(repaymentMethod) || "EARLY_REPAYMENT".equals(repaymentMethod)) {
            double M = i > 0 ? C * i / (1 - Math.pow(1 + i, -n)) : C / n;
            for (int m = 1; m <= n; m++) {
                double interest  = r2(balance * i);
                double principal = r2(Math.min(M - interest, balance));
                balance = r2(Math.max(0, balance - principal));
                rows.add(buildRow(m, principal, interest, insMonthly, balance, startDate));
            }
        } else if ("CONSTANT_PRINCIPAL".equals(repaymentMethod)) {
            double principal = r2(C / n);
            for (int m = 1; m <= n; m++) {
                double interest = r2(balance * i);
                double p = m == n ? r2(balance) : principal;
                balance = r2(Math.max(0, balance - p));
                rows.add(buildRow(m, p, interest, insMonthly, balance, startDate));
            }
        } else if ("IN_FINE".equals(repaymentMethod)) {
            for (int m = 1; m <= n; m++) {
                double interest  = r2(C * i);
                double principal = m == n ? C : 0;
                if (m == n) balance = 0;
                rows.add(buildRow(m, principal, interest, insMonthly, balance, startDate));
            }
        } else if ("DEFERRED".equals(repaymentMethod)) {
            int grace = Math.min(3, n - 1);
            int rem   = n - grace;
            double M  = rem > 0 && i > 0 ? balance * i / (1 - Math.pow(1 + i, -rem)) : balance / (rem > 0 ? rem : 1);
            for (int m = 1; m <= n; m++) {
                if (m <= grace) {
                    double interest = r2(balance * i);
                    rows.add(buildRow(m, 0, interest, insMonthly, balance, startDate));
                } else {
                    double interest  = r2(balance * i);
                    double principal = r2(Math.min(M - interest, balance));
                    balance = r2(Math.max(0, balance - principal));
                    rows.add(buildRow(m, principal, interest, insMonthly, balance, startDate));
                }
            }
        } else {
            double M = r2(C / n);
            for (int m = 1; m <= n; m++) {
                double p = m == n ? r2(balance) : M;
                balance = r2(Math.max(0, balance - p));
                rows.add(buildRow(m, p, 0, insMonthly, balance, startDate));
            }
        }
        return rows;
    }

    private RepaymentScheduleRowDTO buildRow(int month, double principal, double interest,
                                              double insurancePremium, double balance,
                                              java.time.LocalDate startDate) {
        RepaymentScheduleRowDTO dto = new RepaymentScheduleRowDTO();
        dto.setMonth(month);
        dto.setPrincipal(principal);
        dto.setInterest(interest);
        dto.setInsurancePremium(r2(insurancePremium));
        dto.setTotal(r2(principal + interest + insurancePremium));
        dto.setBalance(r2(balance));
        dto.setDueDate(startDate.plusMonths(month));
        dto.setPenaltyAmount(0.0);
        dto.setOverdue(false);
        return dto;
    }

    private static double r2(double n) { return Math.round(n * 100.0) / 100.0; }

    // ══════════════════════════════════════════════════════════════════════════
    // LOAN CONTEXT — Returns existing active loan info for a pending loan
    //   Used by admin approve modal to show reduced rate eligibility
    // ══════════════════════════════════════════════════════════════════════════
    public java.util.Map<String, Object> getLoanContext(Long loanId) {
        Microloan loan = microloanRepository.findById(loanId)
                .orElseThrow(() -> new RuntimeException("Microloan not found: " + loanId));

        User user = loan.getUser();
        List<Microloan> disbursedLoans = microloanRepository.findByUserAndStatus(user, LoanStatus.DISBURSED);
        List<Microloan> approvedLoans  = microloanRepository.findByUserAndStatus(user, LoanStatus.APPROVED);

        boolean hasExistingLoan = !disbursedLoans.isEmpty();
        double existingTotal = disbursedLoans.stream().mapToDouble(Microloan::getAmount).sum()
                             + approvedLoans.stream().mapToDouble(Microloan::getAmount).sum();
        double salary = user.getSalary() != null ? user.getSalary() : 0;

        java.util.Map<String, Object> ctx = new java.util.LinkedHashMap<>();
        ctx.put("hasExistingLoan",   hasExistingLoan);
        ctx.put("existingLoanCount", disbursedLoans.size() + approvedLoans.size());
        ctx.put("existingTotal",     existingTotal);
        ctx.put("applicableSpread",  hasExistingLoan ? 3.0 : 8.0);
        ctx.put("salary",            salary);
        ctx.put("maxMonthly",        salary * 0.4);
        return ctx;
    }

    // ── Check whether a plan exists ───────────────────────────────────────────
    public boolean hasSavedPlan(Long loanId) {
        return microloanRepository.findById(loanId)
                .map(scheduleRepository::existsByMicroloan)
                .orElse(false);
    }

    // ── Mapping helper ────────────────────────────────────────────────────────
    private RepaymentScheduleRowDTO toScheduleDto(RepaymentScheduleRow r) {
        RepaymentScheduleRowDTO dto = new RepaymentScheduleRowDTO();
        dto.setRowId(r.getRowId());
        dto.setMonth(r.getMonth());
        dto.setPrincipal(r.getPrincipal());
        dto.setInterest(r.getInterest());
        dto.setInsurancePremium(r.getInsurancePremium() != null ? r.getInsurancePremium() : 0.0);
        dto.setCancellationPenaltyCharge(r.getCancellationPenaltyCharge() != null ? r.getCancellationPenaltyCharge() : 0.0);
        dto.setTotal(r.getTotal());
        dto.setBalance(r.getBalance());
        dto.setPenaltyAmount(r.getPenaltyAmount() != null ? r.getPenaltyAmount() : 0.0);
        dto.setDueDate(r.getDueDate());
        dto.setOverdue(r.getDueDate() != null && java.time.LocalDate.now().isAfter(r.getDueDate()));
        return dto;
    }

    // ── ADMIN: full create ────────────────────────────────────────────────────
    public MicroloanResponseDTO create(MicroloanRequestDTO dto) {
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Microloan loan = toEntity(dto);
        loan.setUser(user);

        if (dto.getProjectId() != null) {
            Project project = projectRepository.findById(dto.getProjectId())
                    .orElseThrow(() -> new RuntimeException("Project not found"));
            loan.setProject(project);
        }

        if (dto.getInsuranceId() != null) {
            Insurance ins = insuranceRepository.findById(dto.getInsuranceId())
                    .orElseThrow(() -> new RuntimeException("Insurance not found"));
            loan.setInsurance(ins);
            ins.setMicroloan(loan);
        }

        return toResponseDto(microloanRepository.save(loan));
    }

    // ── ADMIN: update ─────────────────────────────────────────────────────────
    public MicroloanResponseDTO update(Long id, MicroloanRequestDTO dto) {
        Microloan loan = microloanRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Microloan not found"));
        updateEntity(loan, dto);
        return toResponseDto(microloanRepository.save(loan));
    }

    // ── Delete (ADMIN) ────────────────────────────────────────────────────────
    public void delete(Long id) {
        microloanRepository.deleteById(id);
    }

    // ── Mappings ──────────────────────────────────────────────────────────────
    private Microloan toEntity(MicroloanRequestDTO dto) {
        Microloan m = new Microloan();
        m.setAmount(dto.getAmount());
        m.setInterestRate(dto.getInterestRate());
        m.setDurationMonths(dto.getDurationMonths());
        m.setRepaymentMethod(dto.getRepaymentMethod());
        m.setRequestDate(dto.getRequestDate() != null ? dto.getRequestDate() : LocalDate.now());
        m.setStatus(dto.getStatus() != null ? dto.getStatus() : LoanStatus.PENDING);
        return m;
    }

    public MicroloanResponseDTO toResponseDto(Microloan m) {
        MicroloanResponseDTO dto = new MicroloanResponseDTO();
        dto.setLoanId(m.getLoanId());
        dto.setAmount(m.getAmount());
        dto.setInterestRate(m.getInterestRate());
        dto.setDurationMonths(m.getDurationMonths());
        dto.setRepaymentMethod(m.getRepaymentMethod());
        dto.setRequestDate(m.getRequestDate());
        dto.setStatus(m.getStatus());

        if (m.getUser() != null) {
            dto.setUserId(m.getUser().getUserId());
            dto.setUserName(m.getUser().getName());
            dto.setUserEmail(m.getUser().getEmail());
        }

        // ✅ Project id + projectName
        if (m.getProject() != null) {
            dto.setProjectId(m.getProject().getProjectId());
            dto.setProjectName(m.getProject().getProjectName());
        } else {
            dto.setProjectId(null);
            dto.setProjectName(null);
        }

        dto.setInsuranceId(m.getInsurance() != null ? m.getInsurance().getInsuranceId() : null);

        return dto;
    }

    private void updateEntity(Microloan m, MicroloanRequestDTO dto) {
        if (dto.getAmount() != null)         m.setAmount(dto.getAmount());
        if (dto.getInterestRate() != null)   m.setInterestRate(dto.getInterestRate());
        if (dto.getDurationMonths() != null)  m.setDurationMonths(dto.getDurationMonths());
        if (dto.getRepaymentMethod() != null) m.setRepaymentMethod(dto.getRepaymentMethod());
        if (dto.getRequestDate() != null)    m.setRequestDate(dto.getRequestDate());
        if (dto.getStatus() != null)         m.setStatus(dto.getStatus());
    }
}