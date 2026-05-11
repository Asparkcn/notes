package cc.aspark.contentservice.service.impl;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.contentservice.mapper.QuestionListMapper;
import cc.aspark.contentservice.model.dto.questionList.CreateQuestionListBody;
import cc.aspark.contentservice.model.dto.questionList.UpdateQuestionListBody;
import cc.aspark.contentservice.model.entity.QuestionList;
import cc.aspark.contentservice.model.entity.QuestionListItem;
import cc.aspark.contentservice.model.vo.questionList.CreateQuestionListVO;
import cc.aspark.contentservice.service.QuestionListItemService;
import cc.aspark.contentservice.service.QuestionListService;
import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionListServiceImpl extends ServiceImpl<QuestionListMapper, QuestionList>
        implements QuestionListService {

    private final QuestionListMapper questionListMapper;
    private final QuestionListItemService questionListItemService;

    @Override
    public ApiResponse<QuestionList> getQuestionList(Long questionListId) {
        return ApiResponseUtil.success("获取题单成功", questionListMapper.selectById(questionListId));
    }

    @Override
    public ApiResponse<List<QuestionList>> getQuestionLists() {
        return ApiResponseUtil.success("获取题单成功", list());
    }

    @Override
    public ApiResponse<CreateQuestionListVO> createQuestionList(CreateQuestionListBody body) {

        QuestionList questionList = BeanUtil.copyProperties(body, QuestionList.class);
        questionList.setCreatedAt(LocalDateTime.now());
        questionList.setUpdatedAt(LocalDateTime.now());

        // 创建题单
        try {
            questionListMapper.insert(questionList);
            return ApiResponseUtil.success("创建题单成功", new CreateQuestionListVO(questionList.getQuestionListId()));
        } catch (Exception e) {
            return ApiResponseUtil.error("创建题单失败");
        }
    }

    @Override
    public ApiResponse<EmptyVO> deleteQuestionList(Long questionListId) {
        // 删除题单，还需要删除题单对应的题单项目
        QuestionList questionList = questionListMapper.selectById(questionListId);

        if (questionList == null) {
            return ApiResponseUtil.error("题单不存在");
        }

        try {
            questionListMapper.deleteById(questionListId);
            // 删除题单对应的所有题单项
            questionListItemService.lambdaUpdate()
                    .eq(QuestionListItem::getQuestionListId, questionListId)
                    .remove();
            return ApiResponseUtil.success("删除题单成功");
        } catch (Exception e) {
            log.error("删除题单失败", e);
            throw new RuntimeException("删除题单失败");
        }
    }

    @Override
    public ApiResponse<EmptyVO> updateQuestionList(Long questionListId, UpdateQuestionListBody body) {

        QuestionList questionList = BeanUtil.copyProperties(body, QuestionList.class);
        questionList.setQuestionListId(questionListId);
        questionList.setUpdatedAt(LocalDateTime.now());

        try {
            questionListMapper.updateById(questionList);
            return ApiResponseUtil.success("更新题单成功");
        } catch (Exception e) {
            return ApiResponseUtil.error("更新题单失败");
        }
    }
}
