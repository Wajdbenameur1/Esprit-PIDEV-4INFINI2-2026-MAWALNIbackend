package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.enums.TransactionType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AccountTransactionRepository extends JpaRepository<AccountTransaction, Long> {

    // Trouver les transactions par carte fournisseur
    List<AccountTransaction> findBySupplierCardSupplierCardId(Long supplierCardId);

    // Trouver les transactions par type
    List<AccountTransaction> findByTransactionType(TransactionType transactionType);

    // Trouver les transactions dans une période
    List<AccountTransaction> findByTransactionDateBetween(LocalDateTime startDate, LocalDateTime endDate);

    // Trouver les transactions par carte et type
    List<AccountTransaction> findBySupplierCardSupplierCardIdAndTransactionType(
            Long supplierCardId, TransactionType transactionType);
    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM AccountTransaction t " +
            "WHERE t.supplierCard.supplierCardId = :cardId " +
            "AND t.transactionDate >= :since " +
            "AND (t.transactionType = 'PAYMENT' OR t.transactionType = 'DEBIT')")
    BigDecimal sumMonthlySpendByCardId(
            @Param("cardId") Long cardId,
            @Param("since") LocalDateTime since
    );
}