package tn.esprit.backendmawalni.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.BlockedAccount;

import java.util.List;

public interface BlockedAccountRepository extends JpaRepository<BlockedAccount, Long> {
    List<BlockedAccount> findByUser_UserId(Long userId);
}
