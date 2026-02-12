package tn.esprit.backendmawalni.entities.enums;

public enum ProjectStatus {
    DRAFT,          // Créé mais pas encore envoyé
    IN_PROGRESS,    // En cours de remplissage
    UNDER_REVIEW,   // Envoyé – en attente admin
    ACCEPTED,       // Accepté
    REJECTED,       // Refusé
    CANCELLED       // Annulé par le client
}
