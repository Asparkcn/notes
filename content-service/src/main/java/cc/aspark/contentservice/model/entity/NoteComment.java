package cc.aspark.contentservice.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.util.Date;

@Data
public class NoteComment {
    @TableId
    private Long id;
    private Long noteId;
    private Long userId;
    private String content;
    private Date createdAt;
    private Date updatedAt;
    private Boolean isDeleted;
} 