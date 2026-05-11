package cc.aspark.contentservice.controller.user;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.contentservice.model.dto.question.QuestionQueryParam;
import cc.aspark.contentservice.model.dto.question.SearchQuestionBody;
import cc.aspark.contentservice.model.vo.question.QuestionNoteVO;
import cc.aspark.contentservice.model.vo.question.QuestionUserVO;
import cc.aspark.contentservice.model.vo.question.QuestionVO;
import cc.aspark.contentservice.service.QuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.Min;
import java.util.List;

@RestController
@RequestMapping("/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;

    /**
     * 用户端获取问题列表
     *
     * @param queryParams 查询参数，用于过滤问题列表（如关键词、分类等）
     * @return 包含用户可见问题的视图对象列表的响应
     */
    @GetMapping
    public ApiResponse<List<QuestionUserVO>> userGetQuestions(@Valid QuestionQueryParam queryParams) {
        return questionService.userGetQuestions(queryParams);
    }

    /**
     * 用户端搜索问题
     *
     * @param body 包含搜索关键词的请求体
     * @return 包含搜索结果的视图对象列表的响应
     */
    @PostMapping("/search")
    public ApiResponse<List<QuestionVO>> searchQuestions(@Valid @RequestBody SearchQuestionBody body) {
        return questionService.searchQuestions(body);
    }

    /**
     * 用户端获取单个问题详情
     *
     * @param questionId 问题ID，必须为正整数
     * @return 包含问题详情及关联笔记的视图对象的响应
     */
    @GetMapping("/{questionId}")
    public ApiResponse<QuestionNoteVO> userGetQuestion(@Min(value = 1, message = "questionId 必须为正整数")
                                                       @PathVariable Long questionId) {
        return questionService.userGetQuestion(questionId);
    }
}
