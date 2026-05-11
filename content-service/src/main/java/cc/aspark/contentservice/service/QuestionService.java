package cc.aspark.contentservice.service;


import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.contentservice.model.dto.question.CreateQuestionBody;
import cc.aspark.contentservice.model.dto.question.QuestionQueryParam;
import cc.aspark.contentservice.model.dto.question.SearchQuestionBody;
import cc.aspark.contentservice.model.dto.question.UpdateQuestionBody;
import cc.aspark.contentservice.model.entity.Question;
import cc.aspark.contentservice.model.vo.question.CreateQuestionVO;
import cc.aspark.contentservice.model.vo.question.QuestionNoteVO;
import cc.aspark.contentservice.model.vo.question.QuestionUserVO;
import cc.aspark.contentservice.model.vo.question.QuestionVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;


public interface QuestionService extends IService<Question> {

    /**
     * 根据问题 ID 批量获取问题信息
     *
     * @param questionIds 问题 ID 列表
     * @return 问题信息
     */
    Map<Long, Question> getQuestionMapByIds(List<Long> questionIds);

    /**
     * 根据查询参数获取问题列表
     *
     * @param queryParams 问题查询参数对象，包含各种查询条件
     * @return 返回一个包含问题列表的ApiResponse对象
     */
    ApiResponse<List<QuestionVO>> getQuestions(QuestionQueryParam queryParams);

    /**
     * 创建问题接口
     * 该方法用于提交一个新的问题，以便在系统中创建问题记录
     *
     * @param createQuestionBody 包含要创建的问题的所有必要信息的请求体
     * @return 返回一个包含创建问题结果的ApiResponse对象，包括新创建问题的 ID
     */
    ApiResponse<CreateQuestionVO> createQuestion(CreateQuestionBody createQuestionBody);

    /**
     * 更新问题信息
     * 该方法通过提供的问题 ID 和更新内容来修改现有问题的信息
     *
     * @param questionId 问题的唯一标识符，用于定位哪个问题需要被更新
     * @param updateQuestionBody 包含了需要更新的问题信息的对象
     * @return 返回一个ApiResponse对象
     */
    ApiResponse<EmptyVO> updateQuestion(Long questionId, UpdateQuestionBody updateQuestionBody);

    /**
     * 删除问题
     * 该方法通过提供的问题 ID 来删除问题记录
     *
     * @param questionId 问题的唯一标识符，用于定位要删除的问题
     * @return 返回一个ApiResponse对象
     */
    ApiResponse<EmptyVO> deleteQuestion(Long questionId);

    /**
     * 用户获取问题列表
     *
     * @param queryParams 问题查询参数对象，包含各种查询条件如用户 ID
     * @return 返回一个携带用户相关信息的题目列表的 ApiResponse 对象
     */
    ApiResponse<List<QuestionUserVO>> userGetQuestions(QuestionQueryParam queryParams);

    /**
     * 用户获取单个问题
     *
     * @param questionId 问题的唯一标识符，用于定位要获取的问题
     * @return 返回一个携带用户相关信息的题目的 ApiResponse 对象
     */
    ApiResponse<QuestionNoteVO> userGetQuestion(Long questionId);

    /**
     * 搜索问题
     *
     * @param body 包含搜索问题的请求体
     * @return 返回一个携带搜索结果的 ApiResponse 对象
     */
    ApiResponse<List<QuestionVO>> searchQuestions(SearchQuestionBody body);
}
