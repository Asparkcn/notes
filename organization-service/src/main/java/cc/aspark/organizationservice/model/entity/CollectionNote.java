package cc.aspark.organizationservice.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CollectionNote {
    @TableId
    private Long id;
    /*
     * 收藏夹ID
     */
    private Long collectionId;

    /*
     * 笔记ID
     */
    private Long noteId;

    /*
     * 创建时间
     */
    private LocalDateTime createdAt;

    /*
     * 更新时间
     */
    private LocalDateTime updatedAt;
}
