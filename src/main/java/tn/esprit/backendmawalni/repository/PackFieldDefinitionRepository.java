package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.PackFieldDefinition;

import java.util.List;

public interface PackFieldDefinitionRepository extends JpaRepository<PackFieldDefinition, Long> {

    List<PackFieldDefinition> findByCreditPack_PackId(Long packId);

    @Modifying
    @Query("DELETE FROM PackFieldDefinition f WHERE f.creditPack.packId = :packId")
    void deleteByPackId(@Param("packId") Long packId);
}
