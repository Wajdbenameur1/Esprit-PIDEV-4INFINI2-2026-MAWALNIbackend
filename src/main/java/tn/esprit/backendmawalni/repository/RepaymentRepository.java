package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Repayment;
import tn.esprit.backendmawalni.entities.User;

import java.util.List;

public interface RepaymentRepository extends JpaRepository<Repayment, Long>{
    List<Repayment> findByLoan_LoanId(Long loanId);

    // All repayments for a given user
    List<Repayment> findByUser(User user);

    // Repayments by status
    List<Repayment> findByStatus(String status);

    // Repayments for a loan filtered by status
    List<Repayment> findByLoan_LoanIdAndStatus(Long loanId, String status);
}
