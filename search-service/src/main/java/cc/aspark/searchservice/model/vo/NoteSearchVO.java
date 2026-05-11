package cc.aspark.searchservice.model.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NoteSearchVO {

    private Long noteId;

    private Long authorId;

    private Long questionId;

    private String questionTitle;

    private String content;

    private Integer likeCount;

    private Integer commentCount;

    private Integer collectCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
