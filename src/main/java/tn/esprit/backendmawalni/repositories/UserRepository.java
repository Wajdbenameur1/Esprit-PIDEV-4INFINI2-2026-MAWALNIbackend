package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.User;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Méthodes dérivées (Spring génère automatiquement la requête)
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByNameContainingIgnoreCase(String name);

    // Si tu as besoin de méthodes plus complexes, tu peux les ajouter plus tard
    // Exemple avec @Query personnalisée :
    // @Query("SELECT u FROM User u WHERE u.role = :role ORDER BY u.name")
    // List<User> findAllByRole(@Param("role") Role role);
}