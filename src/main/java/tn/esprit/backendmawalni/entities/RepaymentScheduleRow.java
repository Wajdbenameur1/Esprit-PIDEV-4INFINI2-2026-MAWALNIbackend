// tn.esprit.backendmawalni.entities/RepaymentScheduleRow.java
package tn.esprit.backendmawalni.entities;

import jakarta.persistence.*;
import lombok.*;

/**
 * One row of the amortisation schedule computed at plan confirmation.
 * Persisted so the client and admin can view it without recomputing.
 */
@Entity
@Table(name = "repayment_schedule_row",
        uniqueConstraints = @UniqueConstraint(columnNames = {"microloan_id", "month"}))
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class RepaymentScheduleRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long rowId;

    /** The loan this row belongs to */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "microloan_id", nullable = false)
    private Microloan microloan;

    /** Instalment number (1-based) */
    @Column(nullable = false)
    private Integer month;

    @Column(nullable = false)
    private Double principal;

    @Column(nullable = false)
    private Double interest;

    /** principal + interest */
    @Column(nullable = false)
    private Double total;

    /** Remaining capital after this instalment */
    @Column(nullable = false)
    private Double balance;

    /** Penalty amount added if this instalment is overdue (default 0). */
    @Column(nullable = false, columnDefinition = "double default 0")
    private Double penaltyAmount = 0.0;

    /** Monthly insurance premium included in this instalment (0 if no insurance). */
    @Column(nullable = false, columnDefinition = "double default 0")
    private Double insurancePremium = 0.0;

    /** Insurance early cancellation penalty charged on this instalment (0 if none). */
    @Column(nullable = false, columnDefinition = "double default 0")
    private Double cancellationPenaltyCharge = 0.0;

    /** Due date for this instalment (set when the repayment plan is confirmed). */
    private java.time.LocalDate dueDate;
}