package cc.aspark.contentservice.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDateTime;


@Data
public class Category {
    /*
     * 分类ID（主键）
     */
    @TableId
    private Long categoryId;

    /*
     * 分类名称
     */
    private String name;

    /*
     * 上级分类ID
     * 为0时表示当前分类是一级分类
     */
    private Long parentCategoryId;

    /*
     * 创建时间
     */
    private LocalDateTime createdAt;

    /*
     * 更新时间
     */
    private LocalDateTime updatedAt;
}
