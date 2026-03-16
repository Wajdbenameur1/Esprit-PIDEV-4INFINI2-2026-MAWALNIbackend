package tn.esprit.backendmawalni.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.PackRequiredDocument;
import java.util.List;

public interface PackRequiredDocumentRepository extends JpaRepository<PackRequiredDocument, Long> {
    List<PackRequiredDocument> findByCreditPack_PackId(Long packId);
}
