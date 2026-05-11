package cc.aspark.contentservice.service;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.contentservice.model.dto.questionList.CreateQuestionListBody;
import cc.aspark.contentservice.model.dto.questionList.UpdateQuestionListBody;
import cc.aspark.contentservice.model.entity.QuestionList;
import cc.aspark.contentservice.model.vo.questionList.CreateQuestionListVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface QuestionListService extends IService<QuestionList> {
    /**
     * 获取题单
     *
     * @return ApiResponse 包含题单的响应对象
     */
    ApiResponse<QuestionList> getQuestionList(Long questionListId);

    /**
     * 获取题单列表
     *
     * @return ApiResponse 包含题单的响应对象
     */
    ApiResponse<List<QuestionList>> getQuestionLists();

    /**
     * 创建新的题单
     *
     * @param body 包含创建题单所需信息的请求体
     * @return ApiResponse 包含新创建的题单信息的响应对象
     */
    ApiResponse<CreateQuestionListVO> createQuestionList(CreateQuestionListBody body);

    /**
     * 删除题单
     *
     * @param questionListId 要删除的题单的ID
     * @return ApiResponse 表示删除操作结果的响应对象
     */
    ApiResponse<EmptyVO> deleteQuestionList(Long questionListId);

    /**
     * 更新题单信息
     *
     * @param questionListId 要更新的题单的ID
     * @param body 包含要更新的题单信息的请求体
     * @return ApiResponse 表示更新操作结果的响应对象
     */
    ApiResponse<EmptyVO> updateQuestionList(Long questionListId, UpdateQuestionListBody body);
}
