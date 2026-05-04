package tn.esprit.backendmawalni.service.impl;

/*
 * ══════════════════════════════════════════════════════════════════════════
 * FRAUD DETECTION — Rule Checklist (all 7 rules, cumulative scoring)
 * ══════════════════════════════════════════════════════════════════════════
 * NOTE: Scoring is delegated to the ML model (FastAPI /predict).
 *       The rules below describe what the model was trained on.
 *       getUserStats() provides real historicalAverage and nbTx24h.
 *
 * Rule 1 — Z-score anomaly (+25 pts)
 *   Z = (amount - historicalAverage) / (historicalAverage * 0.3)
 *   If Z > 2 → +25 points
 *
 * Rule 2 — Unusual hour (+20 pts)
 *   If hour < 6 OR hour > 22 → +20 points
 *
 * Rule 3 — High frequency (+15 pts)
 *   If nbTx24h > 10 → +15 points
 *
 * Rule 4 — Large vs account balance (+20 pts)
 *   If amount / accountBalance > 0.8 → +20 points
 *
 * Rule 5 — Large vs card balance (+20 pts)
 *   If amount / cardBalance > 0.8 → +20 points
 *
 * Rule 6 — Blocked card (+30 pts)
 *   If isCardBlocked == true → +30 points
 *
 * Rule 7 — Risky type + unusual hour (+15 pts)
 *   If transactionType == CASH_OUT OR TRANSFER AND unusual hour → +15 points
 *
 * Alert levels:
 *   score < 30  → NORMAL,   recommendedAction = "Authorize"
 *   score 30-70 → WARNING,  recommendedAction = "Review"
 *   score > 70  → CRITICAL, recommendedAction = "Block", isFraudPredicted = true
 * ══════════════════════════════════════════════════════════════════════════
 */

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.FraudAlertDTO;
import tn.esprit.backendmawalni.dto.FraudMLResponseDTO;
import tn.esprit.backendmawalni.dto.FraudScoreDTO;
import tn.esprit.backendmawalni.entities.AccountTransaction;
import tn.esprit.backendmawalni.entities.enums.CardStatus;
import tn.esprit.backendmawalni.repository.AccountTransactionRepository;
import tn.esprit.backendmawalni.repository.TransactionRiskAssessmentRepository;
import tn.esprit.backendmawalni.service.IFraudScoreService;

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
    private final FraudMLService fraudMLService;
    private final SimpMessagingTemplate messagingTemplate;

    // ── User stats for fraud detection (historicalAverage + nbTx24h) ─────────
    @Override
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getUserStats(Long userId) {
        // Last 30 transactions for historical average
        java.util.List<AccountTransaction> last30 = transactionRepo.findTop30ByUserId(
                userId,
                org.springframework.data.domain.PageRequest.of(0, 30)
        );

        double historicalAverage = last30.stream()
                .mapToDouble(t -> t.getAmount().doubleValue())
                .average()
                .orElse(0.0);

        // Count transactions in last 24 hours
        java.time.LocalDateTime since24h = java.time.LocalDateTime.now().minusHours(24);
        long nbTx24h = transactionRepo.countByUserIdAndDateAfter(userId, since24h);

        java.util.Map<String, Object> stats = new java.util.LinkedHashMap<>();
        stats.put("historicalAverage", Math.round(historicalAverage * 100.0) / 100.0);
        stats.put("nbTx24h", (int) nbTx24h);
        return stats;
    }

    // ── Score une seule transaction par ID ────────────────────────
    @Override
    @Transactional(readOnly = true)
    public FraudScoreDTO scoreTransaction(Long transactionId) {
        AccountTransaction tx = transactionRepo.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaction not found: " + transactionId));
        return buildDTO(tx);
    }

    // ── Score toutes les transactions d'une carte ─────────────────
    @Override
    @Transactional(readOnly = true)
    public List<FraudScoreDTO> scoreAllByCard(Long cardId) {
        return transactionRepo.findBySupplierCardSupplierCardId(cardId)
                .stream()
                .map(this::buildDTO)
                .sorted(Comparator.comparingInt(FraudScoreDTO::getFraudScore).reversed())
                .collect(Collectors.toList());
    }

    // ── Toutes les transactions analysées (score >= 0) ───────────
    @Override
    @Transactional(readOnly = true)
    public List<FraudScoreDTO> getHighRiskTransactions() {
        return transactionRepo.findAll()
                .stream()
                .map(this::buildDTO)
                .sorted(Comparator.comparingInt(FraudScoreDTO::getFraudScore).reversed())
                .collect(Collectors.toList());
    }

    // ── Logique centrale : appel ML uniquement ────────────────────
    private FraudScoreDTO buildDTO(AccountTransaction tx) {

        // Appel FastAPI → RandomForest entraîné sur le dataset réel
        FraudMLResponseDTO ml = fraudMLService.predict(tx);

        int fraudScore = ml.getFraudScore();
        String label   = ml.getLabel();

        // Explication lisible des features envoyées au modèle
        List<String> details = buildExplanation(tx, ml);

        CardStatus cardStatus = tx.getSupplierCard().getStatus();

        FraudScoreDTO result = FraudScoreDTO.builder()
                .transactionId(tx.getTransactionId())
                .amount(tx.getAmount())
                .fraudScore(fraudScore)
                .fraudLabel(label)
                .triggeredRules(details)
                .transactionDate(tx.getTransactionDate())
                .cardStatus(cardStatus != null ? cardStatus.name() : "UNKNOWN")
                .cardId(tx.getSupplierCard().getSupplierCardId())
                .build();

        // Push WebSocket si le modèle détecte un risque
        if (fraudScore >= 40) {
            messagingTemplate.convertAndSend("/topic/fraud-alerts",
                    new FraudAlertDTO(
                            tx.getTransactionId(),
                            tx.getAmount(),
                            fraudScore,
                            label,
                            details,
                            LocalDateTime.now(),
                            tx.getSupplierCard().getSupplierCardId()
                    )
            );
        }

        return result;
    }

    // ── Génère l'explication des features utilisées par le modèle ─
    private List<String> buildExplanation(AccountTransaction tx, FraudMLResponseDTO ml) {
        List<String> details = new ArrayList<>();

        // Probabilité brute du modèle
        details.add(String.format("Probabilité fraude ML : %.1f%%",
                ml.getFraudProbability() * 100));

        // Heure de la transaction
        int hour = tx.getTransactionDate().getHour();
        boolean isNight = hour >= 23 || hour < 6;
        details.add("Heure transaction : " + hour + "h" + (isNight ? " (nocturne)" : ""));

        // Statut carte
        CardStatus status = tx.getSupplierCard().getStatus();
        if (status != null) {
            details.add("Statut carte : " + status.name());
        }

        // Ratio montant / moyenne
        transactionRepo.avgAmountByCardId(tx.getSupplierCard().getSupplierCardId())
                .ifPresent(avg -> {
                    if (avg.compareTo(java.math.BigDecimal.ZERO) > 0) {
                        double ratio = tx.getAmount().doubleValue() / avg.doubleValue();
                        details.add(String.format("Ratio montant/moyenne : %.2fx", ratio));
                    }
                });

        // Risk assessment si présent
        if (tx.getRiskAssessment() != null && tx.getRiskAssessment().getRiskLevel() != null) {
            details.add("Risk assessment : " + tx.getRiskAssessment().getRiskLevel().name());
        }

        return details;
    }
}