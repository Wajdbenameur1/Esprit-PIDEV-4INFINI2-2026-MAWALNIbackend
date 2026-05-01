package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.backendmawalni.dto.ChatMessageDTO;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ChatService;

import java.util.List;
import java.util.Map;@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService    chatService;
    private final UserRepository userRepo;

    @MessageMapping("/chat.send")
    public void sendViaWs(@Payload Map<String, Object> payload,
                          java.security.Principal principal) {
        Long senderId   = userRepo.findByEmail(principal.getName())
                .orElseThrow().getUserId();
        Long receiverId = Long.valueOf(payload.get("receiverId").toString());
        String content  = payload.get("content").toString();
        chatService.sendMessage(senderId, receiverId, content);
    }

    // ── REST : récupérer la conversation ─────────────────────────────────
    @GetMapping("/conversation/{otherUserId}")
    public ResponseEntity<List<ChatMessageDTO>> getConversation(
            @PathVariable Long otherUserId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long myId = userRepo.findByEmail(userDetails.getUsername())
                .orElseThrow().getUserId();
        return ResponseEntity.ok(chatService.getConversation(myId, otherUserId));
    }

    // ── REST : liste des experts disponibles ─────────────────────────────
    @GetMapping("/experts")
    public ResponseEntity<?> getExperts() {
        return ResponseEntity.ok(
                userRepo.findAll().stream()
                        .filter(u -> u.getRole() != null &&
                                "EXPERT".equalsIgnoreCase(u.getRole().name()))
                        .map(u -> Map.of(
                                "userId", u.getUserId(),
                                "name",   u.getName(),
                                "email",  u.getEmail()
                        ))
                        .toList()
        );
    }

    // ── REST : marquer comme lu ───────────────────────────────────────────
    @PutMapping("/read/{senderId}")
    public ResponseEntity<Void> markRead(
            @PathVariable Long senderId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long myId = userRepo.findByEmail(userDetails.getUsername())
                .orElseThrow().getUserId();
        chatService.markRead(senderId, myId);
        return ResponseEntity.ok().build();
    }

    // ── REST : upload fichier + envoyer message en une seule requête ─────────
    @PostMapping("/send-media")
    public ResponseEntity<ChatMessageDTO> sendMedia(
            @RequestParam("file") MultipartFile file,
            @RequestParam("receiverId") Long receiverId,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long senderId = userRepo.findByEmail(userDetails.getUsername()).orElseThrow().getUserId();

            String mime = file.getContentType() != null ? file.getContentType() : "";
            String type = mime.startsWith("image/") ? "image"
                        : mime.startsWith("audio/") ? "audio"
                        : mime.equals("application/pdf") ? "pdf" : "file";
            String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";

            // Sauvegarder localement dans uploads/chat/
            String uploadDir = "uploads/chat/";
            java.nio.file.Path dir = java.nio.file.Paths.get(uploadDir);
            if (!java.nio.file.Files.exists(dir)) java.nio.file.Files.createDirectories(dir);

            String uniqueName = System.currentTimeMillis() + "_" + originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
            java.nio.file.Path dest = dir.resolve(uniqueName);
            java.nio.file.Files.write(dest, file.getBytes());

            String url = "/uploads/chat/" + uniqueName;

            // Encoder et sauvegarder le message
            String content = "MEDIA:" + type + "|" + originalName + "|" + url;
            ChatMessageDTO dto = chatService.sendMessage(senderId, receiverId, content);
            log.info("[Chat] Média sauvegardé: {} → {}", originalName, url);
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            log.error("[Chat] Erreur upload média: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }



}
