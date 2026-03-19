// src/main/java/tn/esprit/backendmawalni/controller/ProfileController.java
package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.io.IOException;
import java.nio.file.*;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;   // ← injecté pour le changement de mot de passe

    private static final String UPLOAD_DIR = "uploads/";

    // ── GET /api/profile/me ───────────────────────────────────────────────────
    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile() {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        return ResponseEntity.ok(Map.of(
                "userId",          user.getUserId(),
                "name",            user.getName()            != null ? user.getName()            : "",
                "email",           user.getEmail()           != null ? user.getEmail()           : "",
                "address",         user.getAddress()         != null ? user.getAddress()         : "",
                "numTelephone",    user.getNumTelephone()    != null ? user.getNumTelephone()    : "",
                "photoUrl",        user.getPhotoUrl()        != null ? user.getPhotoUrl()        : "",
                "idCardPhotoUrl",  user.getIdCardPhotoUrl()  != null ? user.getIdCardPhotoUrl()  : "",
                "payslipPhotoUrl", user.getPayslipPhotoUrl() != null ? user.getPayslipPhotoUrl() : "",
                "role",            user.getRole()            != null ? user.getRole().name()     : "",
                "salary",          user.getSalary()          != null ? user.getSalary()          : 0.0
        ));
    }

    // ── PUT /api/profile/me ───────────────────────────────────────────────────
    @PutMapping("/me")
    public ResponseEntity<?> updateMyProfile(@RequestBody Map<String, Object> body) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        if (body.containsKey("name") && body.get("name") != null && !body.get("name").toString().isBlank())
            user.setName(body.get("name").toString().trim());
        if (body.containsKey("address") && body.get("address") != null)
            user.setAddress(body.get("address").toString().trim());
        if (body.containsKey("numTelephone") && body.get("numTelephone") != null)
            user.setNumTelephone(body.get("numTelephone").toString().trim());
        if (body.containsKey("salary") && body.get("salary") != null) {
            try {
                double salary = Double.parseDouble(body.get("salary").toString());
                if (salary < 0) return ResponseEntity.badRequest().body(Map.of("message", "Salary cannot be negative."));
                user.setSalary(salary);
            } catch (NumberFormatException e) {
                return ResponseEntity.badRequest().body(Map.of("message", "Invalid salary value."));
            }
        }

        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Profile updated successfully"));
    }

    // ── PUT /api/profile/me/password ─────────────────────────────────────────
    @PutMapping("/me/password")
    public ResponseEntity<?> changeMyPassword(@RequestBody Map<String, String> body) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");

        if (oldPassword == null || oldPassword.isBlank() ||
                newPassword == null || newPassword.isBlank())
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Old password and new password are required."));

        if (newPassword.length() < 8)
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "New password must be at least 8 characters."));

        // Vérifier l'ancien mot de passe
        if (!passwordEncoder.matches(oldPassword, user.getPassword()))
            return ResponseEntity.status(400)
                    .body(Map.of("message", "Current password is incorrect."));

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        log.info("Password changed for user: {}", user.getEmail());

        return ResponseEntity.ok(Map.of("message", "Password changed successfully."));
    }

    // ── POST /api/profile/upload/avatar ──────────────────────────────────────
    @PostMapping("/upload/avatar")
    public ResponseEntity<?> uploadAvatar(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        ResponseEntity<?> result = uploadFile(file, "avatars", "avatar");
        if (result.getStatusCode().is2xxSuccessful()) {
            @SuppressWarnings("unchecked")
            Map<String, String> body = (Map<String, String>) result.getBody();
            user.setPhotoUrl(body.get("url"));
            userRepository.save(user);
            log.info("Avatar saved for user {}: {}", user.getEmail(), body.get("url"));
        }
        return result;
    }

    // ── POST /api/profile/upload/id-card ─────────────────────────────────────
    @PostMapping("/upload/id-card")
    public ResponseEntity<?> uploadIdCard(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        ResponseEntity<?> result = uploadFile(file, "id-cards", "id_card");
        if (result.getStatusCode().is2xxSuccessful()) {
            @SuppressWarnings("unchecked")
            Map<String, String> body = (Map<String, String>) result.getBody();
            user.setIdCardPhotoUrl(body.get("url"));
            userRepository.save(user);
            log.info("ID card saved for user {}: {}", user.getEmail(), body.get("url"));
        }
        return result;
    }

    // ── POST /api/profile/upload/payslip ─────────────────────────────────────
    @PostMapping("/upload/payslip")
    public ResponseEntity<?> uploadPayslip(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        ResponseEntity<?> result = uploadFile(file, "payslips", "payslip");
        if (result.getStatusCode().is2xxSuccessful()) {
            @SuppressWarnings("unchecked")
            Map<String, String> body = (Map<String, String>) result.getBody();
            user.setPayslipPhotoUrl(body.get("url"));
            userRepository.save(user);
            log.info("Payslip saved for user {}: {}", user.getEmail(), body.get("url"));
        }
        return result;
    }

    // ── Upload utilitaire ─────────────────────────────────────────────────────
    private ResponseEntity<?> uploadFile(MultipartFile file, String folder, String type) {
        if (file == null || file.isEmpty())
            return ResponseEntity.badRequest().body(Map.of("message", "No file provided"));

        String contentType = file.getContentType();
        if (contentType == null || (!contentType.startsWith("image/") && !contentType.equals("application/pdf")))
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Only images (JPG, PNG) and PDF are accepted"));

        if (file.getSize() > 5 * 1024 * 1024)
            return ResponseEntity.badRequest().body(Map.of("message", "File size must be under 5 MB"));

        try {
            String ext      = contentType.equals("application/pdf") ? ".pdf"
                    : contentType.equals("image/png")       ? ".png" : ".jpg";
            String fileName = type + "_" + UUID.randomUUID() + ext;
            Path uploadPath = Paths.get(UPLOAD_DIR + folder);
            Files.createDirectories(uploadPath);
            Files.copy(file.getInputStream(), uploadPath.resolve(fileName),
                    StandardCopyOption.REPLACE_EXISTING);

            String fileUrl = "/uploads/" + folder + "/" + fileName;
            return ResponseEntity.ok(Map.of("url", fileUrl, "message", "File uploaded successfully"));

        } catch (IOException e) {
            log.error("File upload error", e);
            return ResponseEntity.status(500).body(Map.of("message", "Upload failed: " + e.getMessage()));
        }
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal()))
            return null;
        return userRepository.findByEmail(auth.getName()).orElse(null);
    }
}