package cc.aspark.contentservice.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class QuestionList {
    /*
     * 题单ID（主键）
     */
    @TableId
    private Long questionListId;

    /*
     * 题单名称
     */
    private String name;

    /**
     * 题单类型
     */
    private Integer type;

    /*
     * 题单描述
     */
    private String description;

    /*
     * 创建时间
     */
    private LocalDateTime createdAt;

    /*
     * 更新时间
     */
    private LocalDateTime updatedAt;
}
