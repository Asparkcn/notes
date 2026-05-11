package cc.aspark.searchservice.model.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Data
public class NoteIndexRequest {

    @NotNull(message = "noteId 不能为空")
    private Long noteId;

    @NotNull(message = "authorId 不能为空")
    private Long authorId;

    @NotNull(message = "questionId 不能为空")
    private Long questionId;

    private String questionTitle;

    @NotBlank(message = "笔记内容不能为空")
    private String content;

    private Integer likeCount;

    private Integer commentCount;

    private Integer collectCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
