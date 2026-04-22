package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.OfferResponse;

import java.util.List;

@Repository
public interface OfferResponseRepository extends JpaRepository<OfferResponse, Long> {
    List<OfferResponse> findByProductRequestRequestId(Long requestId);
    List<OfferResponse> findByPartnerEntreprisePartnerEntrepriseId(Long partnerEntrepriseId);
}
