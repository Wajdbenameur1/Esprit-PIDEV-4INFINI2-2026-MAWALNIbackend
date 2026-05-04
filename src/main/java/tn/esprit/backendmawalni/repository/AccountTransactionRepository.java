package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, Long> {

    @EntityGraph(attributePaths = {"supplierCard"})
    List<AccountTransaction> findBySupplierCardSupplierCardId(Long supplierCardId);

    @EntityGraph(attributePaths = {"supplierCard"})
    List<AccountTransaction> findAll();

    List<AccountTransaction> findByTransactionType(TransactionType transactionType);

    List<AccountTransaction> findByTransactionDateBetween(LocalDateTime startDate, LocalDateTime endDate);

    List<AccountTransaction> findBySupplierCardSupplierCardIdAndTransactionType(
            Long supplierCardId, TransactionType transactionType);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM AccountTransaction t " +
            "WHERE t.supplierCard.supplierCardId = :cardId " +
            "AND t.transactionDate >= :since " +
            "AND (t.transactionType = 'PAYMENT' OR t.transactionType = 'DEBIT')")
    BigDecimal sumMonthlySpendByCardId(
            @Param("cardId") Long cardId,
            @Param("since") LocalDateTime since);

    @Query("SELECT AVG(t.amount) FROM AccountTransaction t WHERE t.supplierCard.supplierCardId = :cardId")
    Optional<BigDecimal> avgAmountByCardId(@Param("cardId") Long cardId);

    @Query("SELECT COUNT(t) FROM AccountTransaction t " +
            "WHERE t.supplierCard.supplierCardId = :cardId AND t.transactionDate > :since")
    long countByCardIdAndDateAfter(@Param("cardId") Long cardId, @Param("since") LocalDateTime since);

    // ── User-level stats for fraud detection ─────────────────────────────────

    @Query("SELECT t FROM AccountTransaction t WHERE t.supplierCard.cardAccount.user.userId = :userId ORDER BY t.transactionDate DESC")
    List<AccountTransaction> findTop30ByUserId(@Param("userId") Long userId, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT COUNT(t) FROM AccountTransaction t " +
            "WHERE t.supplierCard.cardAccount.user.userId = :userId AND t.transactionDate > :since")
    long countByUserIdAndDateAfter(@Param("userId") Long userId, @Param("since") LocalDateTime since);
}