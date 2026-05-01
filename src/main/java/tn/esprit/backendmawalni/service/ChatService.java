package tn.esprit.backendmawalni.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backendmawalni.dto.ChatMessageDTO;
import tn.esprit.backendmawalni.entities.ChatMessage;
import tn.esprit.backendmawalni.entities.Notification.NotificationType;
import tn.esprit.backendmawalni.entities.User;
import tn.esprit.backendmawalni.repository.ChatMessageRepository;
import tn.esprit.backendmawalni.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository chatRepo;
    private final UserRepository        userRepo;
    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationService   notificationService;

    @Transactional
    public ChatMessageDTO sendMessage(Long senderId, Long receiverId, String content) {
        User sender   = userRepo.findById(senderId).orElseThrow();
        User receiver = userRepo.findById(receiverId).orElseThrow();

        ChatMessage msg = new ChatMessage();
        msg.setSender(sender);
        msg.setReceiver(receiver);
        msg.setContent(content);
        ChatMessage saved = chatRepo.save(msg);
        log.info("[Chat] Saved id={} sender={} receiver={} len={}", saved.getId(), senderId, receiverId, content.length());

        ChatMessageDTO dto = toDTO(saved);

        // ── Envoyer en temps réel au destinataire via WebSocket ──────────
        messagingTemplate.convertAndSendToUser(receiver.getEmail(), "/queue/chat", dto);

        // ── Notifier via la cloche ────────────────────────────────────────
        String notifPreview;
        if (content.startsWith("MEDIA:")) {
            String[] parts = content.split("\\|", 3);
            String type = parts.length > 0 ? parts[0].replace("MEDIA:", "") : "fichier";
            String name = parts.length > 1 ? parts[1] : "fichier";
            notifPreview = switch (type) {
                case "image" -> "🖼️ " + name;
                case "audio" -> "🎤 Message vocal";
                case "pdf"   -> "📄 " + name;
                default      -> "📎 " + name;
            };
        } else {
            notifPreview = content.length() > 80 ? content.substring(0, 80) + "..." : content;
        }

        notificationService.send(receiverId, NotificationType.INFO,
                "💬 New message from " + sender.getName(),
                notifPreview, "/client/chat", senderId, "CHAT");

        return dto;
    }

    public List<ChatMessageDTO> getConversation(Long userId1, Long userId2) {
        return chatRepo.findConversation(userId1, userId2)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public void markRead(Long senderId, Long receiverId) {
        chatRepo.findConversation(senderId, receiverId).stream()
                .filter(m -> m.getReceiver().getUserId().equals(receiverId) && !m.isRead())
                .forEach(m -> m.setRead(true));
    }

    private ChatMessageDTO toDTO(ChatMessage m) {
        ChatMessageDTO dto = new ChatMessageDTO();
        dto.setId(m.getId());
        dto.setSenderId(m.getSender().getUserId());
        dto.setSenderName(m.getSender().getName());
        dto.setReceiverId(m.getReceiver().getUserId());
        dto.setReceiverName(m.getReceiver().getName());
        dto.setContent(m.getContent());
        dto.setSentAt(m.getSentAt());
        dto.setRead(m.isRead());
        return dto;
    }


}
