package tn.esprit.backendmawalni.entities.enums;

public enum RequestStatus {
    PENDING,           // En attente d'offres
    OFFERS_RECEIVED,   // Des offres ont été soumises
    OFFER_SELECTED,    // Client a choisi une offre
    DELIVERED,         // Partenaire a marqué comme livré
    PAID,              // Client a payé
    CANCELLED
}
