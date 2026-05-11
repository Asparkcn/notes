package cc.aspark.contentservice.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NoteLike {
    @TableId
    private Long id;
    /*
     * 笔记ID
     */
    private Long noteId;

    /*
     * 点赞用户ID
     */
    private Long userId;

    /*
     * 创建时间
     */
    private LocalDateTime createdAt;

    /*
     * 更新时间
     */
    private LocalDateTime updatedAt;
}
