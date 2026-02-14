package tn.esprit.backendmawalni.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Complaints;
import tn.esprit.backendmawalni.entities.enums.ComplaintStatus;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaints, Long> {
    List<Complaints> findByStatus(ComplaintStatus status);

    List<Complaints> findByUser_UserId(Long userId);
}
