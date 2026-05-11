package cc.aspark.contentservice.controller.admin;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.contentservice.model.dto.questionListItem.CreateQuestionListItemBody;
import cc.aspark.contentservice.model.dto.questionListItem.SortQuestionListItemBody;
import cc.aspark.contentservice.model.vo.questionListItem.CreateQuestionListItemVO;
import cc.aspark.contentservice.model.vo.questionListItem.QuestionListItemVO;
import cc.aspark.contentservice.service.QuestionListItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.Min;
import java.util.List;

@RestController("adminQuestionListItemController")
@RequestMapping("/admin/questionlist-items")
@RequiredArgsConstructor
public class QuestionListItemController {

    private final QuestionListItemService questionListItemService;

    /**
     * 获取指定题单中的题单项列表（管理端）。
     *
     * @param questionListId 题单ID，可选参数，若提供则获取指定题单的题单项。
     * @return 包含题单项列表的响应。
     */
    @GetMapping("/{questionListId}")
    public ApiResponse<List<QuestionListItemVO>> getQuestionListItems(
            @Min(value = 1, message = "questionListId 必须为正整数")
            @PathVariable Long questionListId) {
        return questionListItemService.getQuestionListItems(questionListId);
    }

    /**
     * 创建新的题单项。
     *
     * @param body 包含题单项创建信息的请求体。
     * @return 包含创建成功的题单项信息的响应。
     */
    @PostMapping
    public ApiResponse<CreateQuestionListItemVO> createQuestionListItem(
            @Valid
            @RequestBody
            CreateQuestionListItemBody body) {
        return questionListItemService.createQuestionListItem(body);
    }

    /**
     * 删除指定的题单项。
     *
     * @param questionListId 题单ID，必须为正整数。
     * @param questionId     题目ID，必须为正整数。
     * @return 包含删除操作结果的响应。
     */
    @DeleteMapping("/{questionListId}/{questionId}")
    public ApiResponse<EmptyVO> deleteQuestionListItem(
            @Min(value = 1, message = "questionListId 必须为正整数")
            @PathVariable Long questionListId,
            @Min(value = 1, message = "questionId 必须为正整数")
            @PathVariable Long questionId) {
        return questionListItemService.deleteQuestionListItem(questionListId, questionId);
    }

    /**
     * 更新题单项的排序。
     *
     * @param body 包含题单项排序信息的请求体。
     * @return 包含更新操作结果的响应。
     */
    @PatchMapping("/sort")
    public ApiResponse<EmptyVO> sortQuestionListItem(
            @Valid
            @RequestBody
            SortQuestionListItemBody body) {
        return questionListItemService.sortQuestionListItem(body);
    }
}
