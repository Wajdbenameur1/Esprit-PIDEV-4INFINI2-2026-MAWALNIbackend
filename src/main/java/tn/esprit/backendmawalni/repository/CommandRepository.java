package tn.esprit.backendmawalni.repository;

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

    // Commandes liées aux services d'une entreprise partenaire
    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT c FROM Command c WHERE c.service.partnerEntreprise.partnerEntrepriseId = :partnerId")
    List<Command> findByPartnerEntrepriseId(@org.springframework.data.repository.query.Param("partnerId") Long partnerId);
}