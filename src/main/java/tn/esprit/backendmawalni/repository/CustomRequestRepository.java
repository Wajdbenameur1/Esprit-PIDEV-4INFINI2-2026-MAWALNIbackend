package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.CustomRequest;
import tn.esprit.backendmawalni.entities.enums.CustomRequestStatus;
import tn.esprit.backendmawalni.entities.enums.DeliveryStatus;

import java.util.List;

@Repository
public interface CustomRequestRepository extends JpaRepository<CustomRequest, Long> {
    List<CustomRequest> findByClientUserId(Long userId);

    // Demandes IN_PROGRESS dont un item a une category = sector du partenaire (case-insensitive)
    @Query(value = """
        SELECT DISTINCT cr.* FROM custom_request cr
        INNER JOIN request_item ri ON ri.request_id = cr.request_id
        INNER JOIN service s ON s.service_id = ri.service_id
        WHERE cr.status = 'IN_PROGRESS'
          AND (UPPER(s.category) = UPPER(:sector) OR s.category IS NULL)
        """, nativeQuery = true)
    List<CustomRequest> findInProgressBySector(@Param("sector") String sector);

    // Demandes où le partenaire a déjà soumis une offre (pour suivi)
    @Query(value = """
        SELECT DISTINCT cr.* FROM custom_request cr
        INNER JOIN partner_offer po ON po.request_id = cr.request_id
        WHERE po.partner_entreprise_id = :partnerId
        """, nativeQuery = true)
    List<CustomRequest> findByPartnerOffer(@Param("partnerId") Long partnerId);

    List<CustomRequest> findByStatusAndDeliveryStatus(CustomRequestStatus status, DeliveryStatus deliveryStatus);
    List<CustomRequest> findByStatus(CustomRequestStatus status);
}
