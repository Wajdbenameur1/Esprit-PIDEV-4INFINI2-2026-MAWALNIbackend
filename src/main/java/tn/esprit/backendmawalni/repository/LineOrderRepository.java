package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.LineOrder;

import java.util.List;

@Repository
public interface LineOrderRepository extends JpaRepository<LineOrder, Long> {


    List<LineOrder> findByCommandCommandId(Long commandId);

    List<LineOrder> findByServiceServiceId(Long serviceId);


}