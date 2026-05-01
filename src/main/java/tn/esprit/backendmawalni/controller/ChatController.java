package tn.esprit.backendmawalni.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import tn.esprit.backendmawalni.dto.ChatMessageDTO;
import tn.esprit.backendmawalni.repository.UserRepository;
import tn.esprit.backendmawalni.service.ChatService;

import java.util.List;
import java.util.Map;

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



}
