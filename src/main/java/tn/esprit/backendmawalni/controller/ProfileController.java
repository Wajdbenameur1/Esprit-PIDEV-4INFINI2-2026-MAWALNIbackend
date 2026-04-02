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
import tn.esprit.backendmawalni.repository.UserRepository;

import java.io.IOException;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserRepository        userRepository;
    private final PasswordEncoder       passwordEncoder;
    private final AuthenticationManager authenticationManager;

    private static final String UPLOAD_DIR = "uploads/";

    // ── GET /api/profile/me ──────────────────────────────────────────────────
    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile() {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        Map<String, Object> response = new HashMap<>();
        response.put("userId",          user.getUserId());
        response.put("name",            nvl(user.getName()));
        response.put("email",           nvl(user.getEmail()));
        response.put("address",         nvl(user.getAddress()));
        response.put("numTelephone",    nvl(user.getNumTelephone()));
        response.put("photoUrl",        nvl(user.getPhotoUrl()));
        response.put("idCardPhotoUrl",  nvl(user.getIdCardPhotoUrl()));
        response.put("payslipPhotoUrl", nvl(user.getPayslipPhotoUrl()));
        response.put("role",            user.getRole() != null ? user.getRole().name() : "");
        response.put("salary",          user.getSalary() != null ? user.getSalary() : 0.0);
        // ── Situation personnelle ─────────────────────────────────────────────
        response.put("maritalStatus",    user.getMaritalStatus() != null ? user.getMaritalStatus().name() : null);
        response.put("numberOfChildren", user.getNumberOfChildren());
        response.put("housingStatus",    user.getHousingStatus() != null ? user.getHousingStatus().name() : null);

        return ResponseEntity.ok(response);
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
                double salary = Double.parseDouble(body.get("salary").toString());
                if (salary >= 0) user.setSalary(salary);
            } catch (NumberFormatException ignored) {}
        }

        // ── Situation personnelle ─────────────────────────────────────────────
        if (body.containsKey("maritalStatus")) {
            Object val = body.get("maritalStatus");
            if (val == null) {
                user.setMaritalStatus(null);
            } else {
                try {
                    user.setMaritalStatus(MaritalStatus.valueOf(val.toString()));
                } catch (IllegalArgumentException ignored) {}
            }
        }

        if (body.containsKey("numberOfChildren")) {
            Object val = body.get("numberOfChildren");
            if (val == null) {
                user.setNumberOfChildren(null);
            } else {
                try {
                    int n = Integer.parseInt(val.toString());
                    if (n >= 0) user.setNumberOfChildren(n);
                } catch (NumberFormatException ignored) {}
            }
        }

        if (body.containsKey("housingStatus")) {
            Object val = body.get("housingStatus");
            if (val == null) {
                user.setHousingStatus(null);
            } else {
                try {
                    user.setHousingStatus(HousingStatus.valueOf(val.toString()));
                } catch (IllegalArgumentException ignored) {}
            }
        }

        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "Profile updated successfully"));
    }

    // ── PUT /api/profile/me/password ─────────────────────────────────────────
    @PutMapping("/me/password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> body) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");

        if (oldPassword == null || oldPassword.isBlank() ||
                newPassword == null || newPassword.isBlank())
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Both old and new passwords are required"));

        if (newPassword.length() < 8)
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "New password must be at least 8 characters"));

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(user.getEmail(), oldPassword)
            );
        } catch (Exception e) {
            return ResponseEntity.status(400)
                    .body(Map.of("message", "Current password is incorrect"));
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        log.info("Password changed for user: {}", user.getEmail());
        return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
    }

    // ── POST /api/profile/upload/avatar ──────────────────────────────────────
    @PostMapping("/upload/avatar")
    public ResponseEntity<?> uploadAvatar(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        if (user == null) return ResponseEntity.status(401).build();

        ResponseEntity<?> result = uploadFile(file, "avatars", "avatar");
        if (result.getStatusCode().is2xxSuccessful()) {
            @SuppressWarnings("unchecked")
            Map<String, String> b = (Map<String, String>) result.getBody();
            user.setPhotoUrl(b.get("url"));
            userRepository.save(user);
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
            Map<String, String> b = (Map<String, String>) result.getBody();
            user.setIdCardPhotoUrl(b.get("url"));
            userRepository.save(user);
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
            Map<String, String> b = (Map<String, String>) result.getBody();
            user.setPayslipPhotoUrl(b.get("url"));
            userRepository.save(user);
        }
        return result;
    }

    // ── File upload utility ───────────────────────────────────────────────────
    private ResponseEntity<?> uploadFile(MultipartFile file, String folder, String type) {
        if (file == null || file.isEmpty())
            return ResponseEntity.badRequest().body(Map.of("message", "No file provided"));

        String ct = file.getContentType();
        if (ct == null || (!ct.startsWith("image/") && !ct.equals("application/pdf")))
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Only images (JPG, PNG) and PDF are accepted"));

        if (file.getSize() > 5 * 1024 * 1024)
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "File size must be under 5 MB"));

        try {
            String ext      = ct.equals("application/pdf") ? ".pdf"
                    : ct.equals("image/png")       ? ".png" : ".jpg";
            String fileName = type + "_" + UUID.randomUUID() + ext;
            Path uploadPath = Paths.get(UPLOAD_DIR + folder);
            Files.createDirectories(uploadPath);
            Files.copy(file.getInputStream(), uploadPath.resolve(fileName),
                    StandardCopyOption.REPLACE_EXISTING);

            return ResponseEntity.ok(Map.of(
                    "url",     "/uploads/" + folder + "/" + fileName,
                    "message", "File uploaded successfully"
            ));
        } catch (IOException e) {
            log.error("Upload error", e);
            return ResponseEntity.status(500)
                    .body(Map.of("message", "Upload failed: " + e.getMessage()));
        }
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal()))
            return null;
        return userRepository.findByEmail(auth.getName()).orElse(null);
    }

    private static String nvl(String s) { return s != null ? s : ""; }
}