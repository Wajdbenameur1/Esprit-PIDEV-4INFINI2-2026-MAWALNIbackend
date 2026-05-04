package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.FraudScoreDTO;

import java.util.List;

public interface IFraudScoreService {
    FraudScoreDTO scoreTransaction(Long transactionId);
    List<FraudScoreDTO> scoreAllByCard(Long cardId);
    List<FraudScoreDTO> getHighRiskTransactions();
}