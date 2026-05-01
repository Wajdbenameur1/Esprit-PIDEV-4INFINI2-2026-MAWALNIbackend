package tn.esprit.backendmawalni.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import tn.esprit.backendmawalni.entities.Comments;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class CommentDTO {

    private Long commentId;
    private String content;
    private LocalDateTime createdDate;
    private Integer sentimentScore;
    private UserDTO user;
    private List<CommentDTO> replies;

    @Data
    @NoArgsConstructor
    public static class UserDTO {
        private Long userId;
        private String name;
        private String email;
    }

    public static CommentDTO from(Comments c) {
        CommentDTO dto = new CommentDTO();
        dto.setCommentId(c.getCommentId());
        dto.setContent(c.getContent());
        dto.setCreatedDate(c.getCreatedDate());
        dto.setSentimentScore(c.getSentimentScore());

        if (c.getUser() != null) {
            UserDTO u = new UserDTO();
            u.setUserId(c.getUser().getUserId());
            u.setName(c.getUser().getName());
            u.setEmail(c.getUser().getEmail());
            dto.setUser(u);
        }

        if (c.getReplies() != null) {
            dto.setReplies(c.getReplies().stream()
                    .map(CommentDTO::from)
                    .collect(Collectors.toList()));
        }

        return dto;
    }
}
