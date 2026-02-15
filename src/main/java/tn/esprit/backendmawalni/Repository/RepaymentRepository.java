package tn.esprit.backendmawalni.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Repayment;

public interface RepaymentRepository extends JpaRepository<Repayment, Long>{
}
