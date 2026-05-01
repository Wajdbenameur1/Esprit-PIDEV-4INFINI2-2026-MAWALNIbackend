package tn.esprit.backendmawalni.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CommentRequest {
    private String content;
    private Integer sentimentScore;
    private BlogRef blog;
    private ParentRef parent;

    @Data
    @NoArgsConstructor
    public static class BlogRef {
        private Long blogId;
    }

    @Data
    @NoArgsConstructor
    public static class ParentRef {
        private Long commentId;
    }
}
