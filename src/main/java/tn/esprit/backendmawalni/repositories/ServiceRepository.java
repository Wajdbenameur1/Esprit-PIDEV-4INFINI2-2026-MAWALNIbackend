package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.Service;
import java.util.List;

@Repository
public interface ServiceRepository extends JpaRepository<Service, Long> {
    List<Service> findByPartnerEntrepriseId(Long partnerEntrepriseId);
    List<Service> findByNameServiceContainingIgnoreCase(String nameService);
}