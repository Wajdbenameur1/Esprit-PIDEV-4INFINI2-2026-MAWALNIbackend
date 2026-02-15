package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.User;

public interface UserRepository extends JpaRepository<User, Long> {
}
