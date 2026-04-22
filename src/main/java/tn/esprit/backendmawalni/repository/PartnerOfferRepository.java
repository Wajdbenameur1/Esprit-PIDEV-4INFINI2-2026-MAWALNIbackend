package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.PartnerOffer;

import java.util.List;
import java.util.Optional;

@Repository
public interface PartnerOfferRepository extends JpaRepository<PartnerOffer, Long> {
    List<PartnerOffer> findByCustomRequestRequestId(Long requestId);
    List<PartnerOffer> findByPartnerEntreprisePartnerEntrepriseId(Long partnerId);
    Optional<PartnerOffer> findByCustomRequestRequestIdAndPartnerEntreprisePartnerEntrepriseId(Long requestId, Long partnerId);
}
