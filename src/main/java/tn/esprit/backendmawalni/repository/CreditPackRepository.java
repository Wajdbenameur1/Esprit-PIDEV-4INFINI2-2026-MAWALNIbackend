package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.CreditPack;


import java.util.List;

public interface CreditPackRepository extends JpaRepository<CreditPack, Long> {
    boolean existsByName(String name);
    // <- vérification nom unique
}