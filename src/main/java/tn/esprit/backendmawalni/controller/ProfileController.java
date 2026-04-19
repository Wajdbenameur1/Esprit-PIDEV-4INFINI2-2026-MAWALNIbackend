// src/main/java/tn/esprit/backendmawalni/controller/ProfileController.java
package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.entities.enums.HousingStatus;
import tn.esprit.backendmawalni.entities.enums.MaritalStatus;
import tn.esprit.backendmawalni.entities.enums.VerificationStatus;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.AiVerificationService;
import tn.esprit.backendmawalni.service.SignatureExtractionService;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserRepository         userRepository;
    private final PasswordEncoder        passwordEncoder;
    private final AuthenticationManager  authenticationManager;
    private final AiVerificationService  aiVerificationService;
    private final SignatureExtractionService signatureExtractionService;

    private static final String UPLOAD_DIR = "uploads/";

    // ── GET /api/profile/me ──────────────────────────────────────────────────
    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile() {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        Map<String, Object> r = new HashMap<>();
        r.put("userId",          user.getUserId());
        r.put("name",            nvl(user.getName()));
        r.put("email",           nvl(user.getEmail()));
        r.put("address",         nvl(user.getAddress()));
        r.put("numTelephone",    nvl(user.getNumTelephone()));
        r.put("photoUrl",        nvl(user.getPhotoUrl()));
        r.put("idCardPhotoUrl",  nvl(user.getIdCardPhotoUrl()));
        r.put("payslipPhotoUrl", nvl(user.getPayslipPhotoUrl()));
        r.put("role",            user.getRole() != null ? user.getRole().name() : "");
        r.put("salary",          user.getSalary() != null ? user.getSalary() : 0.0);
        r.put("maritalStatus",   user.getMaritalStatus() != null ? user.getMaritalStatus().name() : null);
        r.put("numberOfChildren",user.getNumberOfChildren());
        r.put("housingStatus",   user.getHousingStatus() != null ? user.getHousingStatus().name() : null);
        // ── New KYC fields ────────────────────────────────────────────────────
        r.put("signatureUrl",    nvl(user.getSignatureUrl()));
        r.put("idCardFrontUrl",  nvl(user.getIdCardFrontUrl()));
        r.put("idCardBackUrl",   nvl(user.getIdCardBackUrl()));
        r.put("bankIdentifier",  nvl(user.getBankIdentifier()));
        r.put("bankDocumentUrl", nvl(user.getBankDocumentUrl()));
        r.put("idVerificationStatus",   user.getIdVerificationStatus() != null
                ? user.getIdVerificationStatus().name() : "PENDING");
        r.put("idVerificationDetails",  nvl(user.getIdVerificationDetails()));
        r.put("bankVerificationStatus", user.getBankVerificationStatus() != null
                ? user.getBankVerificationStatus().name() : "PENDING");
        r.put("bankVerificationDetails",nvl(user.getBankVerificationDetails()));
        // ── Payslip verification ──────────────────────────────────────────────
        r.put("payslipVerificationStatus",  user.getPayslipVerificationStatus() != null
                ? user.getPayslipVerificationStatus().name() : "PENDING");
        r.put("payslipVerificationDetails", nvl(user.getPayslipVerificationDetails()));
        return ResponseEntity.ok(r);
    }

    // ── PUT /api/profile/me ──────────────────────────────────────────────────
    @PutMapping("/me")
    public ResponseEntity<?> updateMyProfile(@RequestBody Map<String, Object> body) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        if (body.containsKey("name") && body.get("name") != null) {
            String name = body.get("name").toString().trim();
            if (!name.isBlank()) user.setName(name);
        }
        if (body.containsKey("address") && body.get("address") != null)
            user.setAddress(body.get("address").toString().trim());
        if (body.containsKey("numTelephone") && body.get("numTelephone") != null)
            user.setNumTelephone(body.get("numTelephone").toString().trim());
        if (body.containsKey("salary") && body.get("salary") != null) {
            try {
                double s = Double.parseDouble(body.get("salary").toString());
                if (s >= 0) user.setSalary(s);
            } catch (NumberFormatException ignored) {}
        }
        if (body.containsKey("maritalStatus")) {
            Object val = body.get("maritalStatus");
            if (val == null) user.setMaritalStatus(null);
            else { try { user.setMaritalStatus(MaritalStatus.valueOf(val.toString())); } catch (IllegalArgumentException ignored) {} }
        }
        if (body.containsKey("numberOfChildren")) {
            Object val = body.get("numberOfChildren");
            if (val == null) user.setNumberOfChildren(null);
            else { try { int n = Integer.parseInt(val.toString()); if (n >= 0) user.setNumberOfChildren(n); } catch (NumberFormatException ignored) {} }
        }
        if (body.containsKey("housingStatus")) {
            Object val = body.get("housingStatus");
            if (val == null) user.setHousingStatus(null);
            else { try { user.setHousingStatus(HousingStatus.valueOf(val.toString())); } catch (IllegalArgumentException ignored) {} }
        }
        // Bank identifier – saving only; verification is a separate endpoint
        if (body.containsKey("bankIdentifier") && body.get("bankIdentifier") != null) {
            String rib = body.get("bankIdentifier").toString().trim().replaceAll("\\s+", "");
            user.setBankIdentifier(rib);
            // Reset RIB format verification when value changes
            user.setBankVerificationStatus(VerificationStatus.PENDING);
            user.setBankVerificationDetails(null);
            // Also reset payslip cross-check since the reference RIB changed
            user.setPayslipVerificationStatus(VerificationStatus.PENDING);
            user.setPayslipVerificationDetails(null);
        }

        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Profil mis à jour avec succès"));
    }

    // ── PUT /api/profile/me/password ─────────────────────────────────────────
    @PutMapping("/me/password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> body) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");

        if (oldPassword == null || oldPassword.isBlank() || newPassword == null || newPassword.isBlank())
            return ResponseEntity.badRequest().body(Map.of("message", "Les deux mots de passe sont requis"));
        if (newPassword.length() < 8)
            return ResponseEntity.badRequest().body(Map.of("message", "Le nouveau mot de passe doit contenir au moins 8 caractères"));

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user.getEmail(), oldPassword));
        } catch (Exception e) {
            return ResponseEntity.status(400).body(Map.of("message", "Mot de passe actuel incorrect"));
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Mot de passe modifié avec succès"));
    }

    // ── POST /api/profile/upload/avatar ──────────────────────────────────────
    @PostMapping("/upload/avatar")
    public ResponseEntity<?> uploadAvatar(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();
        ResponseEntity<?> result = uploadFile(file, "avatars", "avatar", false);
        if (result.getStatusCode().is2xxSuccessful()) {
            user.setPhotoUrl(url(result));
            userRepository.save(user);
        }
        return result;
    }

    // ── POST /api/profile/upload/id-card ─────────────────────────────────────
    @PostMapping("/upload/id-card")
    public ResponseEntity<?> uploadIdCard(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();
        ResponseEntity<?> result = uploadFile(file, "id-cards", "id_card", false);
        if (result.getStatusCode().is2xxSuccessful()) {
            user.setIdCardPhotoUrl(url(result));
            userRepository.save(user);
        }
        return result;
    }

    // ── POST /api/profile/upload/payslip ─────────────────────────────────────
    /**
     * Uploads a new payslip file and resets the payslip verification to PENDING,
     * because the new document has not been checked yet.
     */
    @PostMapping("/upload/payslip")
    public ResponseEntity<?> uploadPayslip(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();
        ResponseEntity<?> result = uploadFile(file, "payslips", "payslip", false);
        if (result.getStatusCode().is2xxSuccessful()) {
            user.setPayslipPhotoUrl(url(result));
            // Reset payslip verification whenever a new file is uploaded
            user.setPayslipVerificationStatus(VerificationStatus.PENDING);
            user.setPayslipVerificationDetails(null);
            userRepository.save(user);
        }
        return result;
    }

    // ── POST /api/profile/upload/signature (PNG or JPG) ──────────────────────
    @PostMapping("/upload/signature")
    public ResponseEntity<?> uploadSignature(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        if (file == null || file.isEmpty())
            return ResponseEntity.badRequest().body(Map.of("message", "Aucun fichier fourni"));

        String ct = file.getContentType();
        if (!"image/png".equals(ct) && !"image/jpeg".equals(ct))
            return ResponseEntity.badRequest().body(Map.of("message", "The signature must be a PNG or JPG image only."));

        // Save original first
        ResponseEntity<?> result = uploadFile(file, "signatures", "signature", false);
        if (!result.getStatusCode().is2xxSuccessful()) return result;

        String savedUrl = url(result);

        // ── AI extraction: replace saved file with clean version ─────────────
        try {
            byte[] cleanPng = signatureExtractionService.extractSignature(savedUrl);
            if (cleanPng != null && cleanPng.length > 0) {
                // Overwrite the saved file with the clean extracted signature
                String filePath = savedUrl.startsWith("/") ? savedUrl.substring(1) : savedUrl;
                Path dest = Paths.get(filePath);
                Files.createDirectories(dest.getParent());
                Files.write(dest, cleanPng, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                log.info("[Signature] AI extraction applied for user {}", user.getEmail());
            }
        } catch (Exception e) {
            log.warn("[Signature] AI extraction failed, keeping original: {}", e.getMessage());
        }

        user.setSignatureUrl(savedUrl);
        userRepository.save(user);
        return result;
    }

    // ── POST /api/profile/upload/id-card-front ────────────────────────────────
    @PostMapping("/upload/id-card-front")
    public ResponseEntity<?> uploadIdCardFront(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();
        ResponseEntity<?> result = uploadFile(file, "id-cards", "id_card_front", false);
        if (result.getStatusCode().is2xxSuccessful()) {
            user.setIdCardFrontUrl(url(result));
            // Reset ID verification when a new image is uploaded
            user.setIdVerificationStatus(VerificationStatus.PENDING);
            user.setIdVerificationDetails(null);
            userRepository.save(user);
        }
        return result;
    }

    // ── POST /api/profile/upload/id-card-back ─────────────────────────────────
    @PostMapping("/upload/id-card-back")
    public ResponseEntity<?> uploadIdCardBack(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();
        ResponseEntity<?> result = uploadFile(file, "id-cards", "id_card_back", false);
        if (result.getStatusCode().is2xxSuccessful()) {
            user.setIdCardBackUrl(url(result));
            // Reset ID verification when a new image is uploaded
            user.setIdVerificationStatus(VerificationStatus.PENDING);
            user.setIdVerificationDetails(null);
            userRepository.save(user);
        }
        return result;
    }

    // ── POST /api/profile/verify/identity ─────────────────────────────────────
    /**
     * Triggers AI verification of the CIN (front + back must already be uploaded).
     */
    @PostMapping("/verify/identity")
    public ResponseEntity<?> verifyIdentity() {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        if (user.getIdCardFrontUrl() == null || user.getIdCardFrontUrl().isBlank() ||
                user.getIdCardBackUrl()  == null || user.getIdCardBackUrl().isBlank())
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Veuillez d'abord télécharger la face avant ET la face arrière de votre CIN"));

        log.info("Starting AI identity verification for user {}", user.getEmail());
        AiVerificationService.VerificationResult result =
                aiVerificationService.verifyIdentityCard(
                        user.getIdCardFrontUrl(), user.getIdCardBackUrl());

        user.setIdVerificationStatus(result.valid()
                ? VerificationStatus.VERIFIED : VerificationStatus.REJECTED);
        user.setIdVerificationDetails(result.rawJson() != null ? result.rawJson() : result.summary());
        userRepository.save(user);

        return ResponseEntity.ok(Map.of(
                "status",  user.getIdVerificationStatus().name(),
                "summary", result.summary(),
                "details", result.rawJson() != null ? result.rawJson() : ""
        ));
    }

    // ── POST /api/profile/upload/bank-document ────────────────────────────────
    @PostMapping("/upload/bank-document")
    public ResponseEntity<?> uploadBankDocument(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();
        ResponseEntity<?> result = uploadFile(file, "bank-docs", "bank_doc", false);
        if (result.getStatusCode().is2xxSuccessful()) {
            user.setBankDocumentUrl(url(result));
            // Reset bank verification when a new document is uploaded
            user.setBankVerificationStatus(VerificationStatus.PENDING);
            user.setBankVerificationDetails(null);
            userRepository.save(user);
        }
        return result;
    }

    // ── POST /api/profile/verify/bank ─────────────────────────────────────────
    /**
     * Verifies the bank identifier (RIB) by extracting it from the uploaded
     * bank document and comparing it with the user's saved bankIdentifier.
     */
    @PostMapping("/verify/bank")
    public ResponseEntity<?> verifyBank(@RequestBody(required = false) Map<String, Object> body) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        // Accept RIB from request body (save it too)
        if (body != null && body.containsKey("bankIdentifier") && body.get("bankIdentifier") != null) {
            String rib = body.get("bankIdentifier").toString().trim().replaceAll("\\s+", "");
            if (!rib.isBlank()) user.setBankIdentifier(rib);
        }

        if (user.getBankIdentifier() == null || user.getBankIdentifier().isBlank())
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Veuillez saisir votre RIB avant de vérifier."));

        if (user.getBankDocumentUrl() == null || user.getBankDocumentUrl().isBlank())
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Veuillez d'abord télécharger votre document bancaire (relevé ou attestation RIB)."));

        log.info("[BankVerif] Starting for user {} — RIB: {}", user.getEmail(), user.getBankIdentifier());

        AiVerificationService.VerificationResult result =
                aiVerificationService.verifyBankDocument(user.getBankDocumentUrl(), user.getBankIdentifier());

        boolean ribMatch = false;
        if (result.rawJson() != null) {
            try {
                com.fasterxml.jackson.databind.JsonNode node =
                        new com.fasterxml.jackson.databind.ObjectMapper().readTree(result.rawJson());
                ribMatch = node.path("rib_match").asBoolean(false);
            } catch (Exception ignored) {}
        }

        VerificationStatus status = (result.valid() && ribMatch)
                ? VerificationStatus.VERIFIED : VerificationStatus.REJECTED;

        user.setBankVerificationStatus(status);
        user.setBankVerificationDetails(result.rawJson() != null ? result.rawJson() : result.summary());
        userRepository.save(user);

        return ResponseEntity.ok(Map.of(
                "status",   status.name(),
                "summary",  result.summary(),
                "details",  result.rawJson() != null ? result.rawJson() : "",
                "ribMatch", ribMatch
        ));
    }

    // ── POST /api/profile/verify/payslip ──────────────────────────────────────
    // Removed — payslip is upload-only, no AI verification.

    // ── File upload utility ───────────────────────────────────────────────────
    private ResponseEntity<?> uploadFile(MultipartFile file, String folder,
                                         String type, boolean pngOnly) {
        if (file == null || file.isEmpty())
            return ResponseEntity.badRequest().body(Map.of("message", "Aucun fichier fourni"));

        String ct = file.getContentType();
        if (pngOnly) {
            if (!"image/png".equals(ct))
                return ResponseEntity.badRequest().body(Map.of("message", "Seul le format PNG est accepté"));
        } else {
            if (ct == null || (!ct.startsWith("image/") && !ct.equals("application/pdf")))
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Seuls les images (JPG, PNG) et PDF sont acceptés"));
        }

        if (file.getSize() > 5 * 1024 * 1024)
            return ResponseEntity.badRequest().body(Map.of("message", "Taille maximale : 5 Mo"));

        try {
            String ext = ct.equals("application/pdf") ? ".pdf"
                    : ct.equals("image/png")       ? ".png" : ".jpg";
            String fileName   = type + "_" + UUID.randomUUID() + ext;
            Path   uploadPath = Paths.get(UPLOAD_DIR + folder);
            Files.createDirectories(uploadPath);
            Files.copy(file.getInputStream(), uploadPath.resolve(fileName),
                    StandardCopyOption.REPLACE_EXISTING);
            return ResponseEntity.ok(Map.of(
                    "url",     "/uploads/" + folder + "/" + fileName,
                    "message", "Fichier téléchargé avec succès"
            ));
        } catch (IOException e) {
            log.error("Upload error", e);
            return ResponseEntity.status(500).body(Map.of("message", "Échec du téléchargement : " + e.getMessage()));
        }
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal()))
            return null;
        return userRepository.findByEmail(auth.getName()).orElse(null);
    }

    @SuppressWarnings("unchecked")
    private String url(ResponseEntity<?> r) {
        return ((Map<String, String>) r.getBody()).get("url");
    }

    private static String nvl(String s) { return s != null ? s : ""; }
}