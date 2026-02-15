package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.Command;

import java.util.List;

@Repository
public interface CommandRepository extends JpaRepository<Command, Long> {

    // Trouver les commandes par utilisateur
    List<Command> findByUserId(Long userId);

    // Trouver les commandes par service
    List<Command> findByServiceId(Long serviceId);

    // Trouver les commandes par statut
    List<Command> findByStatus(String status);
}