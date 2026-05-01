package tn.esprit.backendmawalni.service.impl;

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

    // ── Toutes les transactions avec score >= 40 ──────────────────
    @Override
    @Transactional(readOnly = true)
    public List<FraudScoreDTO> getHighRiskTransactions() {
        return transactionRepo.findAll()
                .stream()
                .map(this::buildDTO)
                .filter(dto -> dto.getFraudScore() >= 40)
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