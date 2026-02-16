package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.Payment;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;  // ✅ IMPORTANT


import java.util.Optional;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByCommandId(Long commandId);
    Optional<Payment> findByTransactionId(String transactionId);
    List<Payment> findByStatus(PaymentStatus status);  // ✅ PaymentStatus, PAS String
}