package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.LineOrder;

import java.util.List;

@Repository
public interface LineOrderRepository extends JpaRepository<LineOrder, Long> {

    List<LineOrder> findByCommandCommandId(Long commandId);
    List<LineOrder> findByServiceServiceId(Long serviceId);

    @Query("SELECT COALESCE(SUM(lo.quantity), 0) FROM LineOrder lo " +
           "WHERE lo.service.serviceId = :serviceId " +
           "AND lo.command.status IN (tn.esprit.backendmawalni.entities.enums.CommandStatus.CONFIRMED, tn.esprit.backendmawalni.entities.enums.CommandStatus.PAID)")
    Integer sumConsumedStockByServiceId(@Param("serviceId") Long serviceId);

    @Query("SELECT lo FROM LineOrder lo " +
           "WHERE lo.service.partnerEntreprise.partnerEntrepriseId = :partnerEntrepriseId " +
           "AND lo.command.status IN (tn.esprit.backendmawalni.entities.enums.CommandStatus.CONFIRMED, tn.esprit.backendmawalni.entities.enums.CommandStatus.PAID)")
    List<LineOrder> findConsumedByPartner(@Param("partnerEntrepriseId") Long partnerEntrepriseId);
}
