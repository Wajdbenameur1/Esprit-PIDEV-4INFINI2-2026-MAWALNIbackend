package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.PackFieldDefinition;
import java.util.List;

public interface PackFieldDefinitionRepository extends JpaRepository<PackFieldDefinition, Long> {
    List<PackFieldDefinition> findByCreditPack_PackId(Long packId);
}
