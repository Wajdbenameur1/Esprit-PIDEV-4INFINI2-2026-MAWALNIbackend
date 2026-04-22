package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.ProductRequest;
import tn.esprit.backendmawalni.entities.enums.RequestStatus;

import java.util.List;

@Repository
public interface ProductRequestRepository extends JpaRepository<ProductRequest, Long> {
    List<ProductRequest> findByClientUserId(Long userId);
    List<ProductRequest> findBySector(String sector);
    List<ProductRequest> findBySectorAndStatusNot(String sector, RequestStatus status);
}
