package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;
import java.util.List;

@Repository
public interface PartnerEntrepriseRepository extends JpaRepository<PartnerEntreprise, Long> {
    List<PartnerEntreprise> findByUserId(Long userId);
    List<PartnerEntreprise> findBySector(String sector);
}