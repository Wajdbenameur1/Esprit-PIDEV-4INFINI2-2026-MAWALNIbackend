package tn.esprit.backendmawalni.repository;

import tn.esprit.backendmawalni.entities.FinancialInsight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FinancialInsightRepository extends JpaRepository<FinancialInsight, Long> {

    // Récupérer l'insight lié à un commentaire précis
    FinancialInsight findByComment_CommentId(Long commentId);

    // Tu peux ajouter d'autres méthodes si besoin, par exemple :
    // Récupérer tous les insights d'un type d'indicateur
    // List<FinancialInsight> findByIndicatorType(IndicatorType indicatorType);

}
