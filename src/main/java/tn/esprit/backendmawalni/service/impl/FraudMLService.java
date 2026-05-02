package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tn.esprit.backendmawalni.dto.FraudMLRequestDTO;
import tn.esprit.backendmawalni.dto.FraudMLResponseDTO;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;
import tn.esprit.backendmawalni.repository.AccountTransactionRepository;

@Service
@RequiredArgsConstructor
public class FraudMLService {

    private final RestTemplate restTemplate;
    private final AccountTransactionRepository transactionRepo;

    private static final String ML_API_URL = "http://localhost:8003/predict";

    public FraudMLResponseDTO predict(AccountTransaction tx) {
        try {
            // Moyenne des montants de la carte
            double avgAmount = transactionRepo
                    .avgAmountByCardId(tx.getSupplierCard().getSupplierCardId())
                    .map(java.math.BigDecimal::doubleValue)
                    .orElse(1.0);

            // Risk score et is_high_risk depuis riskAssessment
            double riskScore  = 0.0;
            int isHighRisk    = 0;
            if (tx.getRiskAssessment() != null) {
                if (tx.getRiskAssessment().getRiskScore() != null) {
                    riskScore = tx.getRiskAssessment().getRiskScore().doubleValue();
                }
                if (tx.getRiskAssessment().getRiskLevel() == RiskLevel.HIGH) {
                    isHighRisk = 1;
                }
            }

            // Construction du body — même ordre que le notebook
            FraudMLRequestDTO request = new FraudMLRequestDTO(
                    tx.getAmount().doubleValue(),
                    tx.getTransactionDate().getHour(),
                    tx.getTransactionDate().getDayOfWeek().getValue() - 1, // 0=Lundi
                    tx.getSupplierCard().getStatus().name(),
                    avgAmount,
                    isHighRisk,
                    riskScore
            );

            return restTemplate.postForObject(ML_API_URL, request, FraudMLResponseDTO.class);

        } catch (Exception e) {
            // FastAPI indisponible → fallback silencieux
            FraudMLResponseDTO fallback = new FraudMLResponseDTO();
            fallback.setFraudScore(0);
            fallback.setFraudProbability(0.0);
            fallback.setLabel("NORMAL");
            return fallback;
        }
    }
}



