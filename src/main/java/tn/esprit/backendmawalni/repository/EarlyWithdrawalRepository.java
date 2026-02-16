package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.EarlyWithdrawal;

public interface EarlyWithdrawalRepository extends JpaRepository<EarlyWithdrawal, Long> {
    EarlyWithdrawal findByBlockedAccount_BlockedAccountId(Long blockedAccountId);
}
