package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Microloan;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.LoanStatus;

import java.util.List;

public interface MicroloanRepository extends JpaRepository<Microloan, Long> {

    void deleteByProject_ProjectId(Long projectId);
    List<Microloan> findByUser(User user);
    List<Microloan> findByStatus(LoanStatus status);
    List<Microloan> findByUserAndStatus(User user, LoanStatus status);
    List<Microloan> findByUserOrderByRequestDateDesc(User user);
    List<Microloan> findByProject_ProjectId(Long projectId);
}

