package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.CardAccount;
import tn.esprit.backendmawalni.entities.enums.AccountStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CardAccountRepository extends JpaRepository<CardAccount, Long> {

    // Trouver un compte par numéro
    Optional<CardAccount> findByAccountNumber(String accountNumber);

    // Trouver les comptes par utilisateur
    //List<CardAccount> findByUserUserId(Long userId);

    // Trouver les comptes par statut
    List<CardAccount> findByStatus(AccountStatus status);

    // Trouver les comptes avec un solde supérieur à
    List<CardAccount> findByBalanceGreaterThan(BigDecimal balance);

    // Compter les comptes par utilisateur
    @Query("SELECT COUNT(ca) FROM CardAccount ca WHERE ca.user.userId = :userId")
    Long countAccountsByUserId(@Param("userId") Long userId);

    // Calculer le solde total d'un utilisateur
    @Query("SELECT SUM(ca.balance) FROM CardAccount ca WHERE ca.user.userId = :userId")
    BigDecimal getTotalBalanceByUserId(@Param("userId") Long userId);
}