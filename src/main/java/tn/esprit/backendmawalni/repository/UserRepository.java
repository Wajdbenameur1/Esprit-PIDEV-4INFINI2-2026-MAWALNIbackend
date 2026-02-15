package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.User;

public interface UserRepository extends JpaRepository<User, Long> {
}
