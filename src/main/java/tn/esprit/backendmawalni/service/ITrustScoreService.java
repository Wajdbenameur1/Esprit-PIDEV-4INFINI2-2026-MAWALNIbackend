package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.entities.SupplierCard;

public interface ITrustScoreService {
    int calculateTrustScore(Long cardId);
    void updateTrustScore(SupplierCard card);
    String getTrustLevel(int score);
    String getTrustBadge(int score);
}