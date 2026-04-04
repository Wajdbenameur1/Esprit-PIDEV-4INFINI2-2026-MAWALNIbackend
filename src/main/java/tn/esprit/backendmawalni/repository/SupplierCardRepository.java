package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.esprit.backendmawalni.entities.SupplierCard;
import tn.esprit.backendmawalni.entities.enums.CardStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierCardRepository extends JpaRepository<SupplierCard, Long> {

    // Trouver une carte par numéro
    Optional<SupplierCard> findByCardNumber(String cardNumber);

    // Trouver les cartes par compte
    List<SupplierCard> findByCardAccountAccountId(Long accountId);

    // Trouver les cartes par utilisateur
    //List<SupplierCard> findByUserUserId(Long userId);

    // Trouver les cartes par statut
    List<SupplierCard> findByStatus(CardStatus status);

    // Trouver les cartes expirées
    @Query("SELECT sc FROM SupplierCard sc WHERE sc.expirationDate < :currentDate")
    List<SupplierCard> findExpiredCards(@Param("currentDate") LocalDate currentDate);

    // Trouver les cartes qui expirent bientôt
    @Query("SELECT sc FROM SupplierCard sc WHERE sc.expirationDate BETWEEN :startDate AND :endDate")
    List<SupplierCard> findCardsExpiringBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    // Compter les cartes par compte
    Long countByCardAccountAccountId(Long accountId);
    Optional<SupplierCard> findByCardAccount_AccountNumber(String accountNumber);

}