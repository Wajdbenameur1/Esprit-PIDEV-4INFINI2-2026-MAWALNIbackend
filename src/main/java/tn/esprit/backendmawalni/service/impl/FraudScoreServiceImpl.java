package tn.esprit.backendmawalni.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.FraudScoreDTO;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.enums.CardStatus;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;
import tn.esprit.backendmawalni.repository.AccountTransactionRepository;
import tn.esprit.backendmawalni.repository.TransactionRiskAssessmentRepository;
import tn.esprit.backendmawalni.service.IFraudScoreService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FraudScoreServiceImpl implements IFraudScoreService {

    private final AccountTransactionRepository transactionRepo;
    private final TransactionRiskAssessmentRepository riskRepo;

    @Override
    public FraudScoreDTO scoreTransaction(Long transactionId) {
        AccountTransaction tx = transactionRepo.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaction not found: " + transactionId));
        return computeScore(tx);
    }

    @Override
    public List<FraudScoreDTO> scoreAllByCard(Long cardId) {
        return transactionRepo.findBySupplierCardSupplierCardId(cardId)
                .stream()
                .map(this::computeScore)
                .sorted(Comparator.comparingInt(FraudScoreDTO::getFraudScore).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public List<FraudScoreDTO> getHighRiskTransactions() {
        return transactionRepo.findAll()
                .stream()
                .map(this::computeScore)
                .filter(dto -> dto.getFraudScore() >= 40)
                .sorted(Comparator.comparingInt(FraudScoreDTO::getFraudScore).reversed())
                .collect(Collectors.toList());
    }

    private FraudScoreDTO computeScore(AccountTransaction tx) {
        int[] score = {0};
        List<String> rules = new ArrayList<>();

        // Règle 1 — montant anormal (> 3x la moyenne de la carte)
        transactionRepo.avgAmountByCardId(tx.getSupplierCard().getSupplierCardId())
                .ifPresent(avg -> {
                    if (avg.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal threshold = avg.multiply(new BigDecimal("3"));
                        if (tx.getAmount().compareTo(threshold) > 0) {
                            score[0] += 30;
                            rules.add("Montant anormal (+"
                                    + tx.getAmount().subtract(avg).setScale(0, RoundingMode.HALF_UP)
                                    + " DT vs moyenne)");
                        }
                    }
                });

        // Règle 2 — transaction nocturne (23h–6h)
        int hour = tx.getTransactionDate().getHour();
        if (hour >= 23 || hour < 6) {
            score[0] += 20;
            rules.add("Heure nocturne (" + hour + "h)");
        }

        // Règle 3 — CardStatus : BLOCKED ou EXPIRED
        CardStatus cardStatus = tx.getSupplierCard().getStatus();
        if (cardStatus == CardStatus.BLOCKED || cardStatus == CardStatus.EXPIRED) {
            score[0] += 25;
            rules.add("Carte " + cardStatus.name());
        }

        // Règle 4 — RiskLevel : HIGH uniquement (pas de CRITICAL dans l'enum)
        riskRepo.findTopByTransactionOrderByAssessmentDateDesc(tx)
                .ifPresent(risk -> {
                    if (risk.getRiskLevel() == RiskLevel.HIGH) {
                        score[0] += 15;
                        rules.add("Risk level existant : HIGH");
                    }
                });

        // Règle 5 — vélocité : 3+ tx en moins d'1h sur la même carte
        LocalDateTime oneHourAgo = tx.getTransactionDate().minusHours(1);
        long recentCount = transactionRepo.countByCardIdAndDateAfter(
                tx.getSupplierCard().getSupplierCardId(), oneHourAgo);
        if (recentCount >= 3) {
            score[0] += 10;
            rules.add("Vélocité élevée : " + recentCount + " transactions en 1h");
        }

        int finalScore = Math.min(score[0], 100);
        String label = finalScore >= 70 ? "FRAUD" : finalScore >= 40 ? "SUSPICIOUS" : "NORMAL";

        return FraudScoreDTO.builder()
                .transactionId(tx.getTransactionId())
                .amount(tx.getAmount())
                .fraudScore(finalScore)
                .fraudLabel(label)
                .triggeredRules(rules)
                .transactionDate(tx.getTransactionDate())
                .cardStatus(cardStatus != null ? cardStatus.name() : "UNKNOWN")
                .cardId(tx.getSupplierCard().getSupplierCardId())
                .build();
    }
}