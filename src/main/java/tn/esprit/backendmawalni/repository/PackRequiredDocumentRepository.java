package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.PackRequiredDocument;

import java.util.List;

public interface PackRequiredDocumentRepository extends JpaRepository<PackRequiredDocument, Long> {

    List<PackRequiredDocument> findByCreditPack_PackId(Long packId);

    @Modifying
    @Query("DELETE FROM PackRequiredDocument d WHERE d.creditPack.packId = :packId")
    void deleteByPackId(@Param("packId") Long packId);
}
