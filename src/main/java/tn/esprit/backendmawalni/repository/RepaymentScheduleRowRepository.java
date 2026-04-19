// tn.esprit.backendmawalni.repository/RepaymentScheduleRowRepository.java
package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.esprit.backendmawalni.entities.RepaymentScheduleRow;
import tn.esprit.backendmawalni.entities.Microloan;

import java.time.LocalDate;
import java.util.List;

public interface RepaymentScheduleRowRepository extends JpaRepository<RepaymentScheduleRow, Long> {

    List<RepaymentScheduleRow> findByMicroloanOrderByMonthAsc(Microloan microloan);
    boolean existsByMicroloan(Microloan microloan);
    void deleteByMicroloan(Microloan microloan);

    /** All overdue rows that have no penalty yet (dueDate passed, penaltyAmount == 0) */
    @Query("SELECT r FROM RepaymentScheduleRow r WHERE r.dueDate < :today AND r.penaltyAmount = 0")
    List<RepaymentScheduleRow> findOverdueWithoutPenalty(LocalDate today);

    /** All overdue rows (for recurring daily penalty increase) */
    @Query("SELECT r FROM RepaymentScheduleRow r WHERE r.dueDate < :today")
    List<RepaymentScheduleRow> findAllOverdue(LocalDate today);

    /** Rows due in exactly N days (for reminders) */
    @Query("SELECT r FROM RepaymentScheduleRow r WHERE r.dueDate = :targetDate")
    List<RepaymentScheduleRow> findByDueDate(LocalDate targetDate);

    /** All rows with dueDate between today and window — eagerly fetches microloan + user */
    @Query("SELECT r FROM RepaymentScheduleRow r JOIN FETCH r.microloan m JOIN FETCH m.user WHERE r.dueDate >= :today AND r.dueDate <= :window")
    List<RepaymentScheduleRow> findUpcomingWithUser(LocalDate today, LocalDate window);

    /** All overdue rows — eagerly fetches microloan + user */
    @Query("SELECT r FROM RepaymentScheduleRow r JOIN FETCH r.microloan m JOIN FETCH m.user WHERE r.dueDate < :today")
    List<RepaymentScheduleRow> findAllOverdueWithUser(LocalDate today);
}