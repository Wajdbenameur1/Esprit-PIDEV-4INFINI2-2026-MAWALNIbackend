package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.exceptions.ResourceNotFoundException;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ICloudinaryService;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "http://localhost:4200")
public class PhotoUploadController {

    private final ICloudinaryService cloudinaryService;
    private final UserRepository userRepository;

    /**
     * Upload photo de référence en base64 (prise via caméra Angular)
     * Appelé lors de l'inscription ou depuis le profil
     */
    @PostMapping("/{userId}/upload-photo")
    public ResponseEntity<?> uploadPhoto(
            @PathVariable Long userId,
            @RequestBody Map<String, String> body) {

        String base64Data = body.get("photo");

        if (base64Data == null || base64Data.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Photo manquante"));
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User", "userId", userId));

        try {
            String photoUrl = cloudinaryService.uploadBase64(
                    base64Data, "mawalni/users/" + userId);

            user.setPhotoUrl(photoUrl);
            userRepository.save(user);

            log.info("Photo de référence mise à jour pour user {}", userId);

            return ResponseEntity.ok(Map.of(
                    "photoUrl", photoUrl,
                    "message",  "Photo enregistrée avec succès ✅"
            ));

        } catch (Exception e) {
            log.error("Erreur upload photo : {}", e.getMessage());
            return ResponseEntity.status(500)
                    .body(Map.of("error", "Erreur lors de l'upload de la photo"));
        }
    }
}