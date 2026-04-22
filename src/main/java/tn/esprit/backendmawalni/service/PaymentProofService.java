package tn.esprit.backendmawalni.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.OcrAnalysisResult;
import tn.esprit.backendmawalni.dto.PaymentProofDecisionDTO;
import tn.esprit.backendmawalni.dto.PaymentProofResponseDTO;
import tn.esprit.backendmawalni.entities.BlockedAccount;
import tn.esprit.backendmawalni.entities.PaymentProof;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.BlockedAccountStatus;
import tn.esprit.backendmawalni.entities.enums.PaymentProofStatus;
import tn.esprit.backendmawalni.entities.enums.Role;
import tn.esprit.backendmawalni.repository.BlockedAccountRepository;
import tn.esprit.backendmawalni.repository.PaymentProofRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentProofService {

    private final PaymentProofRepository paymentProofRepository;
    private final BlockedAccountRepository blockedAccountRepository;
    private final UserRepository userRepository;
    private final OcrAnalysisService ocrAnalysisService;
    private final BlockedAccountService blockedAccountService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PaymentProofService(PaymentProofRepository paymentProofRepository,
                               BlockedAccountRepository blockedAccountRepository,
                               UserRepository userRepository,
                               OcrAnalysisService ocrAnalysisService,
                               BlockedAccountService blockedAccountService) {
        this.paymentProofRepository = paymentProofRepository;
        this.blockedAccountRepository = blockedAccountRepository;
        this.userRepository = userRepository;
        this.ocrAnalysisService = ocrAnalysisService;
        this.blockedAccountService = blockedAccountService;
    }

    public PaymentProofResponseDTO upload(Long blockedAccountId, MultipartFile file, String userEmail) {
        try {
            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + userEmail));

            BlockedAccount blockedAccount = blockedAccountRepository.findById(blockedAccountId)
                    .orElseThrow(() -> new IllegalArgumentException("Blocked account not found with id: " + blockedAccountId));

            if (blockedAccount.getUser() == null || !blockedAccount.getUser().getUserId().equals(user.getUserId())) {
                throw new IllegalStateException("You are not allowed to upload proof for this account");
            }

            if (blockedAccount.getStatus() == BlockedAccountStatus.ACTIVE) {
                throw new IllegalStateException("This account is already active");
            }

            if (file == null || file.isEmpty()) {
                throw new IllegalArgumentException("File is required");
            }

            String originalFileName = file.getOriginalFilename();
            String extension = getExtension(originalFileName);
            String storedFileName = UUID.randomUUID() + (extension.isBlank() ? "" : "." + extension);

            Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "payment-proofs");
            Files.createDirectories(uploadDir);

            Path filePath = uploadDir.resolve(storedFileName);
            Files.copy(file.getInputStream(), filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            File savedFile = filePath.toFile();

            OcrAnalysisResult analysis = ocrAnalysisService.analyzePaymentProof(savedFile, blockedAccount);

            VerificationResult verification = verifyProofAgainstAccount(blockedAccount, analysis);

            System.out.println("EXPECTED AMOUNT = " + blockedAccount.getAmount());
            System.out.println("EXPECTED RIB = " + blockedAccount.getRib());
            System.out.println("FINAL SCORE = " + verification.verificationScore());
            System.out.println("SUSPICIOUS = " + verification.suspicious());
            System.out.println("AMOUNT MATCHES = " + verification.amountMatches());
            System.out.println("RIB MATCHES = " + verification.ribMatches());
            System.out.println("REFERENCE FOUND = " + verification.referenceFound());
            System.out.println("PAYMENT DATE FOUND = " + verification.paymentDateFound());

            // ✅ Sérialiser mismatchReasons en JSON pour persister en base
            String mismatchJson = serializeReasons(verification.mismatchReasons());

            PaymentProof paymentProof = PaymentProof.builder()
                    .originalFileName(originalFileName)
                    .storedFileName(storedFileName)
                    .filePath(filePath.toString())
                    .fileUrl("/uploads/payment-proofs/" + storedFileName)
                    .contentType(file.getContentType())
                    .fileSize(file.getSize())
                    .uploadedAt(LocalDateTime.now())
                    .ocrExtractedText(analysis.getExtractedText())
                    .detectedAmount(analysis.getDetectedAmount())
                    .detectedRib(analysis.getDetectedRib())
                    .detectedReference(analysis.getDetectedReference())
                    .detectedPaymentDate(analysis.getDetectedPaymentDate())
                    .verificationScore(verification.verificationScore())
                    .suspicious(verification.suspicious())
                    // ✅ Persister les résultats de vérification
                    .amountMatches(verification.amountMatches())
                    .ribMatches(verification.ribMatches())
                    .referenceFound(verification.referenceFound())
                    .paymentDateFound(verification.paymentDateFound())
                    .mismatchReasonsJson(mismatchJson)
                    .status(PaymentProofStatus.PENDING_REVIEW)
                    .adminComment(null)
                    .blockedAccount(blockedAccount)
                    .uploadedBy(user)
                    .reviewedBy(null)
                    .reviewedAt(null)
                    .build();

            PaymentProof saved = paymentProofRepository.save(paymentProof);

            blockedAccount.setStatus(BlockedAccountStatus.PENDING_ADMIN_APPROVAL);
            blockedAccountRepository.save(blockedAccount);

            return toDTO(saved);
        } catch (Exception e) {
            System.out.println("ERROR IN upload()");
            e.printStackTrace();
            throw new RuntimeException("Upload payment proof failed: " + e.getMessage(), e);
        }
    }

    public List<PaymentProofResponseDTO> getMyProofs(Long blockedAccountId, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + userEmail));

        BlockedAccount blockedAccount = blockedAccountRepository.findById(blockedAccountId)
                .orElseThrow(() -> new IllegalArgumentException("Blocked account not found with id: " + blockedAccountId));

        if (blockedAccount.getUser() == null || !blockedAccount.getUser().getUserId().equals(user.getUserId())) {
            throw new IllegalStateException("You are not allowed to view proofs for this account");
        }

        return paymentProofRepository.findByBlockedAccount_BlockedAccountId(blockedAccountId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public List<PaymentProofResponseDTO> getPendingProofs(String adminEmail) {
        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + adminEmail));

        if (admin.getRole() == null || admin.getRole() != Role.Admin) {
            throw new IllegalStateException("Access denied: admin only");
        }

        return paymentProofRepository.findByStatus(PaymentProofStatus.PENDING_REVIEW)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public PaymentProofResponseDTO decide(Long proofId, PaymentProofDecisionDTO dto, String adminEmail) {
        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new IllegalArgumentException("Admin not found with email: " + adminEmail));

        if (admin.getRole() == null || admin.getRole() != Role.Admin) {
            throw new IllegalStateException("Access denied: admin only");
        }

        PaymentProof proof = paymentProofRepository.findById(proofId)
                .orElseThrow(() -> new IllegalArgumentException("Payment proof not found with id: " + proofId));

        BlockedAccount blockedAccount = proof.getBlockedAccount();

        if (dto.isApproved()) {
            proof.setStatus(PaymentProofStatus.APPROVED);
            proof.setAdminComment(dto.getAdminComment());
            proof.setReviewedBy(admin);
            proof.setReviewedAt(LocalDateTime.now());
            paymentProofRepository.save(proof);

            blockedAccount.setStatus(BlockedAccountStatus.ACTIVE);
            blockedAccountRepository.save(blockedAccount);
        } else {
            proof.setStatus(PaymentProofStatus.REJECTED);
            proof.setAdminComment(dto.getAdminComment());
            proof.setReviewedBy(admin);
            proof.setReviewedAt(LocalDateTime.now());
            paymentProofRepository.save(proof);

            blockedAccount.setStatus(BlockedAccountStatus.REJECTED);
            blockedAccountRepository.save(blockedAccount);
        }

        return toDTO(proof);
    }

    private VerificationResult verifyProofAgainstAccount(BlockedAccount blockedAccount, OcrAnalysisResult analysis) {
        Double expectedAmount = blockedAccount.getAmount();
        String expectedRib = blockedAccount.getRib();

        Double detectedAmount = analysis.getDetectedAmount();
        String detectedRib = analysis.getDetectedRib();
        String detectedReference = analysis.getDetectedReference();
        LocalDateTime detectedPaymentDate = analysis.getDetectedPaymentDate();

        boolean amountMatches = false;
        boolean ribMatches = false;
        boolean referenceFound = detectedReference != null && !detectedReference.isBlank();
        boolean paymentDateFound = detectedPaymentDate != null;

        boolean suspicious = false;
        double score = 0.0;
        List<String> reasons = new ArrayList<>();

        if (detectedAmount != null && expectedAmount != null) {
            double diff = Math.abs(detectedAmount - expectedAmount);
            if (diff < 0.01) {
                amountMatches = true;
                score += 40;
            } else {
                reasons.add("Detected amount does not match expected amount.");
                suspicious = true;
            }
        } else {
            reasons.add("Amount could not be verified.");
            suspicious = true;
        }

        if (detectedRib != null && expectedRib != null) {
            String detectedRibClean = detectedRib.replaceAll("\\s+", "");
            String expectedRibClean = expectedRib.replaceAll("\\s+", "");

            if (detectedRibClean.equals(expectedRibClean)) {
                ribMatches = true;
                score += 40;
            } else {
                reasons.add("Detected RIB does not match blocked account RIB.");
                suspicious = true;
            }
        } else {
            reasons.add("RIB could not be verified.");
            suspicious = true;
        }

        if (referenceFound) {
            score += 10;
        } else {
            reasons.add("Reference not detected.");
        }

        if (paymentDateFound) {
            score += 10;
        } else {
            reasons.add("Payment date not detected.");
        }

        if (!amountMatches && !ribMatches) {
            score = Math.min(score, 20);
            suspicious = true;
        } else if (!amountMatches || !ribMatches) {
            score = Math.min(score, 55);
            suspicious = true;
        }

        score = Math.max(0, Math.min(100, score));

        return new VerificationResult(
                score,
                suspicious,
                amountMatches,
                ribMatches,
                referenceFound,
                paymentDateFound,
                reasons
        );
    }

    // ✅ toDTO() simplifié : lit directement depuis la base, ne recalcule plus rien
    private PaymentProofResponseDTO toDTO(PaymentProof proof) {
        BlockedAccount account = proof.getBlockedAccount();

        Double expectedAmount = account != null ? account.getAmount() : null;
        String expectedRib = account != null ? account.getRib() : null;

        // Lire les valeurs persistées — si null (anciens enregistrements), fallback à false
        boolean amountMatches = Boolean.TRUE.equals(proof.getAmountMatches());
        boolean ribMatches = Boolean.TRUE.equals(proof.getRibMatches());
        boolean referenceFound = Boolean.TRUE.equals(proof.getReferenceFound());
        boolean paymentDateFound = Boolean.TRUE.equals(proof.getPaymentDateFound());

        List<String> mismatchReasons = deserializeReasons(proof.getMismatchReasonsJson());

        return PaymentProofResponseDTO.builder()
                .paymentProofId(proof.getPaymentProofId())
                .originalFileName(proof.getOriginalFileName())
                .fileUrl(proof.getFileUrl())
                .contentType(proof.getContentType())
                .fileSize(proof.getFileSize())
                .uploadedAt(proof.getUploadedAt())
                .ocrExtractedText(proof.getOcrExtractedText())
                .detectedAmount(proof.getDetectedAmount())
                .detectedRib(proof.getDetectedRib())
                .detectedReference(proof.getDetectedReference())
                .detectedPaymentDate(proof.getDetectedPaymentDate())
                .verificationScore(proof.getVerificationScore())
                .suspicious(proof.getSuspicious())
                .status(proof.getStatus() != null ? proof.getStatus().name() : null)
                .adminComment(proof.getAdminComment())
                .blockedAccountId(account != null ? account.getBlockedAccountId() : null)
                .uploadedByUserId(proof.getUploadedBy() != null ? proof.getUploadedBy().getUserId() : null)
                .uploadedByName(proof.getUploadedBy() != null ? proof.getUploadedBy().getName() : null)
                .reviewedByName(proof.getReviewedBy() != null ? proof.getReviewedBy().getName() : null)
                .expectedAmount(expectedAmount)
                .expectedRib(expectedRib)
                .amountMatches(amountMatches)
                .ribMatches(ribMatches)
                .referenceFound(referenceFound)
                .paymentDateFound(paymentDateFound)
                .scoreLevel(getScoreLevel(proof.getVerificationScore()))
                .mismatchReasons(mismatchReasons)
                .build();
    }

    private String serializeReasons(List<String> reasons) {
        if (reasons == null || reasons.isEmpty()) return "[]";
        try {
            return objectMapper.writeValueAsString(reasons);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    private List<String> deserializeReasons(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String getScoreLevel(Double score) {
        if (score == null) return "UNKNOWN";
        if (score >= 80) return "STRONG";
        if (score >= 60) return "MEDIUM";
        return "LOW";
    }

    private String getExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
    }

    private record VerificationResult(
            Double verificationScore,
            Boolean suspicious,
            Boolean amountMatches,
            Boolean ribMatches,
            Boolean referenceFound,
            Boolean paymentDateFound,
            List<String> mismatchReasons
    ) {}
}