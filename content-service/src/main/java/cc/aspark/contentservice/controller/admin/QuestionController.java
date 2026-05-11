package cc.aspark.contentservice.controller.admin;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.contentservice.model.dto.question.CreateQuestionBody;
import cc.aspark.contentservice.model.dto.question.QuestionQueryParam;
import cc.aspark.contentservice.model.dto.question.UpdateQuestionBody;
import cc.aspark.contentservice.model.vo.question.CreateQuestionVO;
import cc.aspark.contentservice.model.vo.question.QuestionVO;
import cc.aspark.contentservice.service.QuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.Min;
import java.util.List;

@RestController("adminQuestionController")
@RequestMapping("/admin/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    /**
     * 管理端获取问题列表
     *
     * @param queryParams 查询参数，用于过滤问题列表（如关键词、时间范围等）
     * @return 包含所有问题的视图对象列表的响应
     */
    @GetMapping
    public ApiResponse<List<QuestionVO>> getQuestions(@Valid QuestionQueryParam queryParams) {
        return questionService.getQuestions(queryParams);
    }

    /**
     * 管理端创建新问题
     *
     * @param createQuestionBody 创建问题的请求体，包含问题的标题、内容等信息
     * @return 包含新创建问题视图对象的响应
     */
    @PostMapping
    public ApiResponse<CreateQuestionVO> createQuestion(@Valid @RequestBody CreateQuestionBody createQuestionBody) {
        return questionService.createQuestion(createQuestionBody);
    }

    /**
     * 管理端更新问题
     *
     * @param questionId         问题ID，必须为正整数
     * @param updateQuestionBody 更新问题的请求体，包含要更新的字段和值
     * @return 空视图对象的响应，表示更新操作成功
     */
    @PatchMapping("/{questionId}")
    public ApiResponse<EmptyVO> updateQuestion(@Min(value = 1, message = "questionId 必须为正整数")
                                               @PathVariable Long questionId,
                                               @Valid @RequestBody UpdateQuestionBody updateQuestionBody) {
        return questionService.updateQuestion(questionId, updateQuestionBody);
    }

    /**
     * 管理端删除问题
     *
     * @param questionId 问题ID，必须为正整数
     * @return 空视图对象的响应，表示删除操作成功
     */
    @DeleteMapping("/{questionId}")
    public ApiResponse<EmptyVO> deleteQuestion(@Min(value = 1, message = "questionId 必须为正整数")
                                               @PathVariable Long questionId) {
        return questionService.deleteQuestion(questionId);
    }
}
