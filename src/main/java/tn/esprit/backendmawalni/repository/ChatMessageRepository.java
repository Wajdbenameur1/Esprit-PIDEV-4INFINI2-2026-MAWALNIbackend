package tn.esprit.backendmawalni.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.backendmawalni.entities.ChatMessage;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("""
        SELECT m FROM ChatMessage m
        WHERE (m.sender.userId = :userId1 AND m.receiver.userId = :userId2)
           OR (m.sender.userId = :userId2 AND m.receiver.userId = :userId1)
        ORDER BY m.sentAt ASC
    """)
    List<ChatMessage> findConversation(@Param("userId1") Long userId1,
                                       @Param("userId2") Long userId2);

    @Query("""
        SELECT DISTINCT
            CASE WHEN m.sender.userId = :userId THEN m.receiver
                 ELSE m.sender END
        FROM ChatMessage m
        WHERE m.sender.userId = :userId OR m.receiver.userId = :userId
    """)
    List<Object> findConversationPartners(@Param("userId") Long userId);

    long countBySender_UserIdAndReceiver_UserIdAndReadFalse(Long senderId, Long receiverId);
}
