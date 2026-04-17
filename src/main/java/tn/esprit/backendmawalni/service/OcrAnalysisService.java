package tn.esprit.backendmawalni.service;

import tn.esprit.backendmawalni.dto.OcrAnalysisResult;
import tn.esprit.backendmawalni.entities.BlockedAccount;

import java.io.File;

public interface OcrAnalysisService {
    OcrAnalysisResult analyzePaymentProof(File file, BlockedAccount blockedAccount);
}
