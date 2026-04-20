package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.Payment;
import tn.esprit.backendmawalni.entities.enums.PaymentStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("SELECT p FROM Payment p WHERE p.command.commandId = :commandId")
    Optional<Payment> findByCommandId(@Param("commandId") Long commandId);

    Optional<Payment> findByTransactionId(String transactionId);

    List<Payment> findByStatus(PaymentStatus status);

    // Paiements liés aux services d'une entreprise partenaire
    @Query("SELECT p FROM Payment p WHERE p.command.service.partnerEntreprise.partnerEntrepriseId = :partnerId")
    List<Payment> findByPartnerEntrepriseId(@Param("partnerId") Long partnerId);
}