package cc.aspark.contentservice.service.impl;

import cc.aspark.common.context.UserContext;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.common.model.base.Pagination;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.contentservice.mapper.NoteMapper;
import cc.aspark.contentservice.mapper.QuestionListItemMapper;
import cc.aspark.contentservice.model.dto.questionListItem.CreateQuestionListItemBody;
import cc.aspark.contentservice.model.dto.questionListItem.QuestionListItemQueryParams;
import cc.aspark.contentservice.model.dto.questionListItem.SortQuestionListItemBody;
import cc.aspark.contentservice.model.entity.Question;
import cc.aspark.contentservice.model.entity.QuestionListItem;
import cc.aspark.contentservice.model.vo.question.BaseQuestionVO;
import cc.aspark.contentservice.model.vo.questionListItem.CreateQuestionListItemVO;
import cc.aspark.contentservice.model.vo.questionListItem.QuestionListItemUserVO;
import cc.aspark.contentservice.model.vo.questionListItem.QuestionListItemVO;
import cc.aspark.contentservice.service.QuestionListItemService;
import cc.aspark.contentservice.service.QuestionService;
import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionListItemServiceImpl extends ServiceImpl<QuestionListItemMapper, QuestionListItem>
        implements QuestionListItemService {

    private final QuestionListItemMapper questionListItemMapper;
    private final NoteMapper noteMapper;
    private final QuestionService questionService;

    @Override
    public ApiResponse<List<QuestionListItemUserVO>> userGetQuestionListItems(QuestionListItemQueryParams queryParams) {
        Page<QuestionListItem> page = new Page<>(queryParams.getPage(), queryParams.getPageSize());
        page = lambdaQuery()
                .eq(QuestionListItem::getQuestionListId, queryParams.getQuestionListId())
                .page(page);

        Pagination pagination = new Pagination(queryParams.getPage(), queryParams.getPageSize(), page.getTotal());

        // 获取题单题目 id
        List<Long> questionIds = page.getRecords().stream().map(QuestionListItem::getQuestionId).toList();

        // 获取题单题目详情
        Map<Long, List<Question>> questionMap = questionService.listByIds(questionIds)
                .stream().collect(Collectors.groupingBy(Question::getQuestionId));

        final Set<Long> userFinishedQuestionIds;

        // 如果是登录状态，则筛选出当前题单中的用户完成的题目 ID
        if (UserContext.get() != null && UserContext.get().isLogin() && CollectionUtils.isNotEmpty(questionIds)) {
            userFinishedQuestionIds =
            noteMapper.filterFinishedQuestionIdsByUser(UserContext.get().getUserId(), questionIds);
        } else {
            userFinishedQuestionIds = Collections.emptySet();
        }

        // 将 QuestionListItem 映射为带用户状态的 QuestionListItemUserVO
        List<QuestionListItemUserVO> list = page.getRecords().stream().map(questionListItem -> {
            QuestionListItemUserVO questionListItemUserVO = BeanUtil.copyProperties(questionListItem, QuestionListItemUserVO.class);
            QuestionListItemUserVO.UserQuestionStatus userQuestionStatus = new QuestionListItemUserVO.UserQuestionStatus();

            if (UserContext.get() != null && UserContext.get().isLogin()) {  // 当前是登录状态
                userQuestionStatus.setFinished(userFinishedQuestionIds.contains(questionListItem.getQuestionId()));
            } else {
                userQuestionStatus.setFinished(false);
            }

            questionListItemUserVO.setUserQuestionStatus(userQuestionStatus);
            List<Question> questionList = questionMap.get(questionListItem.getQuestionId());
            if (CollectionUtils.isNotEmpty(questionList)) {
                BaseQuestionVO baseQuestionVO = BeanUtil.copyProperties(questionList.get(0), BaseQuestionVO.class);
                questionListItemUserVO.setQuestion(baseQuestionVO);
            } else {
                questionListItemUserVO.setQuestion(new BaseQuestionVO());
            }

            return questionListItemUserVO;
        }).toList();

        return ApiResponseUtil.success("获取用户题单项列表成功", list, pagination);
    }

    @Override
    public ApiResponse<List<QuestionListItemVO>> getQuestionListItems(Long questionListId) {
        List<QuestionListItem> questionListItems = lambdaQuery().eq(QuestionListItem::getQuestionListId, questionListId).list();
        List<QuestionListItemVO> questionListItemVOS = BeanUtil.copyToList(questionListItems, QuestionListItemVO.class);
        return ApiResponseUtil.success("获取题单项列表成功", questionListItemVOS);
    }

    @Override
    public ApiResponse<CreateQuestionListItemVO> createQuestionListItem(CreateQuestionListItemBody body) {

        QuestionListItem questionListItem = BeanUtil.copyProperties(body, QuestionListItem.class);
        questionListItem.setCreatedAt(LocalDateTime.now());
        questionListItem.setUpdatedAt(LocalDateTime.now());

        try {
            // 生成题单项的 rank
            int rank = questionListItemMapper.nextRank(body.getQuestionListId());
            questionListItem.setRank(rank);

            questionListItemMapper.insert(questionListItem);
            return ApiResponseUtil.success("创建题单项成功", new CreateQuestionListItemVO(rank));
        } catch (Exception e) {
            return ApiResponseUtil.error("创建题单项失败");
        }
    }

    @Override
    public ApiResponse<EmptyVO> deleteQuestionListItem(Long questionListId, Long questionId) {
        try {
            lambdaUpdate()
                    .eq(QuestionListItem::getQuestionListId, questionListId)
                    .eq(QuestionListItem::getQuestionId, questionId)
                    .remove();
            return ApiResponseUtil.success("删除题单项成功");
        } catch (Exception e) {
            return ApiResponseUtil.error("删除题单项失败");
        }
    }

    @Override
    public ApiResponse<EmptyVO> sortQuestionListItem(SortQuestionListItemBody body) {
        // TODO: 待优化
        List<Long> questionIds = body.getQuestionIds();
        Long questionListId = body.getQuestionListId();

        try {
            for (int i = 0; i < questionIds.size(); i++) {
                QuestionListItem questionListItem = new QuestionListItem();
                questionListItem.setQuestionId(questionIds.get(i));
                questionListItem.setQuestionListId(questionListId);
                questionListItem.setRank(i + 1);
                questionListItemMapper.updateQuestionRank(questionListItem);
            }
            return ApiResponseUtil.success("题单项排序成功");
        } catch (Exception e) {
            return ApiResponseUtil.error("题单项排序失败");
        }
    }
}
