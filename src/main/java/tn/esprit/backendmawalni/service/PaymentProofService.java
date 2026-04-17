package tn.esprit.backendmawalni.service;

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
import tn.esprit.backendmawalni.repository.BlockedAccountRepository;
import tn.esprit.backendmawalni.repository.PaymentProofRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentProofService {

    private final PaymentProofRepository paymentProofRepository;
    private final BlockedAccountRepository blockedAccountRepository;
    private final UserRepository userRepository;
    private final OcrAnalysisService ocrAnalysisService;
    private final BlockedAccountService blockedAccountService;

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
            System.out.println("UPLOAD START");
            System.out.println("blockedAccountId = " + blockedAccountId);
            System.out.println("userEmail = " + userEmail);
            System.out.println("fileName = " + (file != null ? file.getOriginalFilename() : "null"));

            User user = userRepository.findByEmail(userEmail)
                    .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + userEmail));
            System.out.println("USER FOUND");

            BlockedAccount blockedAccount = blockedAccountRepository.findById(blockedAccountId)
                    .orElseThrow(() -> new IllegalArgumentException("Blocked account not found with id: " + blockedAccountId));
            System.out.println("ACCOUNT FOUND");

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

// absolute path under project root
            Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "payment-proofs");
            Files.createDirectories(uploadDir);

            Path filePath = uploadDir.resolve(storedFileName);

// copy file manually instead of transferTo
            Files.copy(file.getInputStream(), filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            System.out.println("FILE SAVED TO: " + filePath.toAbsolutePath());

            File savedFile = filePath.toFile();

            OcrAnalysisResult analysis = ocrAnalysisService.analyzePaymentProof(savedFile, blockedAccount);
            System.out.println("OCR DONE");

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
                    .verificationScore(analysis.getScore())
                    .suspicious(analysis.getSuspicious())
                    .status(PaymentProofStatus.PENDING_REVIEW)
                    .adminComment(null)
                    .blockedAccount(blockedAccount)
                    .uploadedBy(user)
                    .reviewedBy(null)
                    .reviewedAt(null)
                    .build();

            PaymentProof saved = paymentProofRepository.save(paymentProof);
            System.out.println("PAYMENT PROOF SAVED");

            blockedAccount.setStatus(BlockedAccountStatus.PENDING_ADMIN_APPROVAL);
            blockedAccountRepository.save(blockedAccount);
            System.out.println("ACCOUNT STATUS UPDATED");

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

        if (admin.getRole() == null || !admin.getRole().name().equals("ADMIN")) {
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

        if (admin.getRole() == null || !admin.getRole().name().equals("ADMIN")) {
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

            blockedAccountService.updateStatus(blockedAccount.getBlockedAccountId(), BlockedAccountStatus.ACTIVE);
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

    private PaymentProofResponseDTO toDTO(PaymentProof proof) {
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
                .blockedAccountId(proof.getBlockedAccount() != null ? proof.getBlockedAccount().getBlockedAccountId() : null)
                .uploadedByUserId(proof.getUploadedBy() != null ? proof.getUploadedBy().getUserId() : null)
                .uploadedByName(proof.getUploadedBy() != null ? proof.getUploadedBy().getName() : null)
                .reviewedByName(proof.getReviewedBy() != null ? proof.getReviewedBy().getName() : null)
                .build();
    }

    private String getExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
    }
}