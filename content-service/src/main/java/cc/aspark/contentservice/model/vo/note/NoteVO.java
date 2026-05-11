package cc.aspark.contentservice.model.vo.note;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NoteVO {
    private Long noteId;
    private String content;
    private Boolean needCollapsed = false;
    private String displayContent;
    private Integer likeCount;
    private Integer commentCount;
    private Integer collectCount;
    private LocalDateTime createdAt;
    private SimpleAuthorVO author;
    private UserActionsVO userActions;
    private SimpleQuestionVO question;

    @Data
    public static class SimpleAuthorVO {
        private Long userId;
        private String username;
        private String avatarUrl;
    }

    @Data
    public static class UserActionsVO {
        private Boolean isLiked = false;
        private Boolean isCollected = false;
    }

    @Data
    public static class SimpleQuestionVO {
        private Long questionId;
        private String title;
    }
}
