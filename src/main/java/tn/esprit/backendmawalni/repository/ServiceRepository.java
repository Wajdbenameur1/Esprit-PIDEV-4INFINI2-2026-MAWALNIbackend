package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.Service;

import java.util.List;

@Repository
public interface ServiceRepository extends JpaRepository<Service, Long> {

    // Charge partnerEntreprise + user + creditScore en une seule requête
    @Query("SELECT s FROM Service s " +
            "LEFT JOIN FETCH s.partnerEntreprise pe " +
            "LEFT JOIN FETCH pe.user u " +
            "LEFT JOIN FETCH u.creditScore")
    List<Service> findAllWithPartner();

    @Query("SELECT s FROM Service s " +
            "LEFT JOIN FETCH s.partnerEntreprise pe " +
            "LEFT JOIN FETCH pe.user u " +
            "LEFT JOIN FETCH u.creditScore " +
            "WHERE pe.partnerEntrepriseId = :partnerEntrepriseId")
    List<Service> findByPartnerEntrepriseId(@Param("partnerEntrepriseId") Long partnerEntrepriseId);

    List<Service> findByNameServiceContainingIgnoreCase(String nameService);

    List<Service> findByCategory(String category);

    @Query("SELECT DISTINCT s.category FROM Service s WHERE s.category IS NOT NULL AND s.category <> ''")
    List<String> findAllDistinctCategories();

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query("UPDATE Service s SET s.nameService = :name, s.description = :desc, s.price = :price, s.category = :cat WHERE s.serviceId = :id")
    void updateFieldsOnly(@Param("id") Long id,
                          @Param("name") String name,
                          @Param("desc") String desc,
                          @Param("price") java.math.BigDecimal price,
                          @Param("cat") String cat);
}