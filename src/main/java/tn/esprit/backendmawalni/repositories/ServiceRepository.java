package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.Service;

import java.util.List;

@Repository
public interface ServiceRepository extends JpaRepository<Service, Long> {

    @Query("SELECT s FROM Service s WHERE s.partnerEntreprise.partnerEntrepriseId = :partnerEntrepriseId")
    List<Service> findByPartnerEntrepriseId(@Param("partnerEntrepriseId") Long partnerEntrepriseId);

    List<Service> findByNameServiceContainingIgnoreCase(String nameService);
}