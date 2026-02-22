package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.PartnerEntreprise;

import java.util.List;

@Repository
public interface PartnerEntrepriseRepository extends JpaRepository<PartnerEntreprise, Long> {

    @Query("SELECT p FROM PartnerEntreprise p WHERE p.user.userId = :userId")
    List<PartnerEntreprise> findByUserId(@Param("userId") Long userId);

    List<PartnerEntreprise> findBySector(String sector);
}