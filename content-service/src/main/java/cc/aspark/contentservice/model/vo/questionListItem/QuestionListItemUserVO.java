package cc.aspark.contentservice.model.vo.questionListItem;

import cc.aspark.contentservice.model.vo.question.BaseQuestionVO;
import lombok.Data;

@Data
public class QuestionListItemUserVO {
    /**
     * 题单ID（联合主键）
     */
    private Long questionListId;

    /**
     * 题目ID（联合主键）
     */
    private BaseQuestionVO question;

    /**
     * 用户是否完成了这道题
     */
    private UserQuestionStatus userQuestionStatus;

    /*
     * 题单内题目的顺序，从1开始
     */
    private Integer rank;

    @Data
    public static class UserQuestionStatus {
        private boolean finished;
    }
}
