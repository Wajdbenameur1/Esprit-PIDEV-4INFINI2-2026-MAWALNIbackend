package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.LineOrder;
import java.util.List;

@Repository
public interface LineOrderRepository extends JpaRepository<LineOrder, Long> {

    // Trouver les lignes de commande par commande
    List<LineOrder> findByCommandId(Long commandId);

    // Trouver les lignes de commande par service
    List<LineOrder> findByServiceId(Long serviceId);
}