package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.enums.TransactionType;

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
}