package tn.esprit.backendmawalni.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.entities.SupplierCard;
import tn.esprit.backendmawalni.entities.TransactionRiskAssessment;
import tn.esprit.backendmawalni.entities.enums.RiskLevel;
import tn.esprit.backendmawalni.repository.SupplierCardRepository;
import tn.esprit.backendmawalni.repository.TransactionRiskAssessmentRepository;
import tn.esprit.backendmawalni.service.ITrustScoreService;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TrustScoreServiceImpl implements ITrustScoreService {

    private final TransactionRiskAssessmentRepository riskRepo;
    private final SupplierCardRepository cardRepo;

    @Override
    public int calculateTrustScore(Long cardId) {
        List<TransactionRiskAssessment> assessments = riskRepo.findLast30ByCardId(cardId);

        if (assessments.isEmpty()) return 50;

        long low  = assessments.stream().filter(a -> a.getRiskLevel() == RiskLevel.LOW).count();
        long med  = assessments.stream().filter(a -> a.getRiskLevel() == RiskLevel.MEDIUM).count();
        long high = assessments.stream().filter(a -> a.getRiskLevel() == RiskLevel.HIGH).count();

        int score = 50 + (int)(low * 3) + (int)(med) - (int)(high * 5);
        return Math.max(0, Math.min(100, score));
    }

    @Override
    public void updateTrustScore(SupplierCard card) {
        if (card == null) return;
        int score = calculateTrustScore(card.getSupplierCardId());
        card.setTrustScore(score);
        cardRepo.save(card);
    }

    @Override
    public String getTrustLevel(int score) {
        if (score >= 80) return "Excellent";
        if (score >= 60) return "Bon";
        if (score >= 40) return "Moyen";
        return "Faible";
    }

    @Override
    public String getTrustBadge(int score) {
        if (score >= 80) return "green";
        if (score >= 60) return "blue";
        if (score >= 40) return "orange";
        return "red";
    }
}