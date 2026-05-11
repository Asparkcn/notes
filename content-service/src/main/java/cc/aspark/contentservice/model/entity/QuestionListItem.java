package cc.aspark.contentservice.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class QuestionListItem {
    @TableId
    private Long id;
    /*
     * 题单ID
     */
    private Long questionListId;

    /*
     * 题目ID
     */
    private Long questionId;

    /*
     * 题单内题目的顺序，从1开始
     */
    @TableField("`rank`")
    private Integer rank;

    /*
     * 创建时间
     */
    private LocalDateTime createdAt;

    /*
     * 更新时间
     */
    private LocalDateTime updatedAt;
}
