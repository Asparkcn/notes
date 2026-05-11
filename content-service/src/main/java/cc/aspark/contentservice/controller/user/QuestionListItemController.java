package cc.aspark.contentservice.controller.user;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.contentservice.model.dto.questionListItem.QuestionListItemQueryParams;
import cc.aspark.contentservice.model.vo.questionListItem.QuestionListItemUserVO;
import cc.aspark.contentservice.service.QuestionListItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/questionlist-items")
@RequiredArgsConstructor
public class QuestionListItemController {

    private final QuestionListItemService questionListItemService;

    /**
     * 获取指定题单中的题单项列表（用户端）。
     *
     * @param queryParams 查询参数
     * @return 包含题单项列表的响应。
     */
    @GetMapping
    public ApiResponse<List<QuestionListItemUserVO>> userGetQuestionListItems(
            @Valid QuestionListItemQueryParams queryParams) {
        return questionListItemService.userGetQuestionListItems(queryParams);
    }

}
