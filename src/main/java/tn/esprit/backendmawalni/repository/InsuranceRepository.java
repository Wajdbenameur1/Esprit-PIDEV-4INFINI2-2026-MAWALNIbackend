package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.entities.Insurance;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.InsuranceStatus;

import java.time.LocalDate;
import java.util.List;

public interface InsuranceRepository extends JpaRepository<Insurance, Long> {

    List<Insurance> findByUser(User user);

    List<Insurance> findByStatus(String status);

    /**
     * Bulk-expire all ACTIVE policies whose endDate is before today
     * and no renewal is pending. Uses direct JPQL UPDATE to bypass
     * entity cache and ensure the change is committed immediately.
     */
    @Modifying
    @Transactional
    @Query("UPDATE Insurance i SET i.status = :expired " +
           "WHERE i.status = :active AND i.endDate < :today AND i.renewalRequested = false")
    int expireOverduePolicies(
            @Param("active")  InsuranceStatus active,
            @Param("expired") InsuranceStatus expired,
            @Param("today")   LocalDate today);
}
