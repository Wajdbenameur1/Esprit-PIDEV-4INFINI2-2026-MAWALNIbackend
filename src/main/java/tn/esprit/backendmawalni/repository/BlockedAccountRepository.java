package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.BlockedAccount;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;

import java.time.LocalDateTime;
import java.util.List;

public interface BlockedAccountRepository extends JpaRepository<BlockedAccount, Long> {

    List<BlockedAccount> findByUser_UserId(Long userId);

    List<BlockedAccount> findByStatusAndEndDateBefore(
            BlockedAccountStatus status,
            LocalDateTime dateTime
    );

    List<BlockedAccount> findByStatusAndEndDateBetween(
            BlockedAccountStatus status,
            LocalDateTime start,
            LocalDateTime end
    );

    boolean existsByRib(String rib);
}