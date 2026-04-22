package tn.esprit.backendmawalni.service;

import org.springframework.stereotype.Service;
import tn.esprit.backendmawalni.dto.OcrAnalysisResult;
import tn.esprit.backendmawalni.entities.BlockedAccount;

import java.io.File;
import java.time.LocalDateTime;

@Service
public class MockOcrAnalysisService implements OcrAnalysisService {

    @Override
    public OcrAnalysisResult analyzePaymentProof(File file, BlockedAccount blockedAccount) {
        double score = 0.0;

        Double detectedAmount = blockedAccount.getAmount();
        String detectedRib = blockedAccount.getRib();
        String detectedReference = "TXN-" + System.currentTimeMillis();
        String extractedText = "Mock OCR result for receipt: " + file.getName();

        if (blockedAccount.getAmount() != null && detectedAmount != null) {
            double diff = Math.abs(blockedAccount.getAmount() - detectedAmount);

            if (diff == 0) {
                score += 40;
            } else if (diff <= 5) {
                score += 25;
            } else {
                score += 5;
            }
        }

        if (blockedAccount.getRib() != null && blockedAccount.getRib().equals(detectedRib)) {
            score += 35;
        }

        if (detectedReference != null && !detectedReference.isBlank()) {
            score += 15;
        }

        if (file.exists() && file.length() > 0) {
            score += 10;
        }

        if (score > 100) {
            score = 100;
        }

        return OcrAnalysisResult.builder()
                .extractedText(extractedText)
                .detectedAmount(detectedAmount)
                .detectedRib(detectedRib)
                .detectedReference(detectedReference)
                .detectedPaymentDate(LocalDateTime.now())
                .score(score)
                .suspicious(score < 60)
                .build();
    }
}