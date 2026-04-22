package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.PaymentProof;
import tn.esprit.backendmawalni.entities.enums.PaymentProofStatus;

import java.util.List;

public interface PaymentProofRepository extends JpaRepository<PaymentProof, Long> {
    List<PaymentProof> findByBlockedAccount_BlockedAccountId(Long blockedAccountId);
    List<PaymentProof> findByStatus(PaymentProofStatus status);
}