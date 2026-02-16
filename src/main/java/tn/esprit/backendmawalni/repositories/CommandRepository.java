package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.Command;
import tn.esprit.backendmawalni.entities.enums.CommandStatus;  // ← IMPORTANT

import java.util.List;

@Repository
public interface CommandRepository extends JpaRepository<Command, Long> {
    List<Command> findByUserUserId(Long userId);
    List<Command> findByStatus(CommandStatus status);
    List<Command> findByServiceServiceId(Long serviceId);
    // ← CommandStatus, PAS String
}