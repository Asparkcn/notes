package cc.aspark.contentservice.service.impl;

import cc.aspark.common.context.UserContext;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.common.model.base.Pagination;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.contentservice.mapper.QuestionMapper;
import cc.aspark.contentservice.model.dto.question.CreateQuestionBody;
import cc.aspark.contentservice.model.dto.question.QuestionQueryParam;
import cc.aspark.contentservice.model.dto.question.SearchQuestionBody;
import cc.aspark.contentservice.model.dto.question.UpdateQuestionBody;
import cc.aspark.contentservice.model.entity.Category;
import cc.aspark.contentservice.model.entity.Note;
import cc.aspark.contentservice.model.entity.Question;
import cc.aspark.contentservice.model.vo.question.CreateQuestionVO;
import cc.aspark.contentservice.model.vo.question.QuestionNoteVO;
import cc.aspark.contentservice.model.vo.question.QuestionUserVO;
import cc.aspark.contentservice.model.vo.question.QuestionVO;
import cc.aspark.contentservice.service.QuestionService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBuckets;
import org.redisson.api.RedissonClient;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl extends ServiceImpl<QuestionMapper, Question>
        implements QuestionService {

    private final QuestionMapper questionMapper;
    private final RedissonClient redissonClient;
    private static final String QUESTION_DETAIL = "question:detail:";

    @Override
    public Map<Long, Question> getQuestionMapByIds(List<Long> questionIds) {
        // 处理空数组的情况
        if (questionIds.isEmpty()) return Collections.emptyMap();
        return getQuestionsWithCache(questionIds);
    }

    private Map<Long, Question> getQuestionsWithCache(List<Long> questionIds) {
        HashMap<Long, Question> result = new HashMap<>();
        List<Long> uncachedIds = new ArrayList<>();

        Map<String, Long> keyToIdMap = questionIds.stream().collect(Collectors.toMap(id -> QUESTION_DETAIL + id, id -> id));
        try {
            RBuckets buckets = redissonClient.getBuckets();
            Map<String, Object> cache = buckets.get(keyToIdMap.keySet().toArray(new String[0]));
            keyToIdMap.forEach((key, value) -> {
                Object cacheObj = cache.get(key);
                if (cacheObj instanceof Question question) {
                    result.put(question.getQuestionId(), question);
                } else if (!"EMPTY".equals(cacheObj)) {
                    uncachedIds.add(value);
                }
            });

            // 查询未命中的缓存
            if (CollectionUtil.isNotEmpty(uncachedIds)) {
                Set<Long> foundIds = new HashSet<>();
                Map<String, Object> toBatch = new HashMap<>();
                questionMapper.selectByIds(uncachedIds).forEach(question -> {
                    result.put(question.getQuestionId(), question);
                    foundIds.add(question.getQuestionId());
                    toBatch.put(QUESTION_DETAIL + question.getQuestionId(), question);
                });

                // 缓存空值
                uncachedIds.forEach(id -> {
                    if (!foundIds.contains(id)) {
                        toBatch.put(QUESTION_DETAIL + id, "EMPTY");
                    }
                });
                buckets.trySet(toBatch);
            }
        } catch (Exception e) {
            log.warn(e.getMessage(), e);
            // 缓存失败，直接查数据库
            List<Question> questions = questionMapper.selectByIds(questionIds);
            return questions.stream().collect(Collectors.toMap(Question::getQuestionId, q -> q));
        }
        return result;
    }

    @Override
    public ApiResponse<List<QuestionVO>> getQuestions(QuestionQueryParam queryParams) {

        Page<Question> questionPage = getQuestionPage(queryParams);
        Pagination pagination = new Pagination(queryParams.getPage(), queryParams.getPageSize(), questionPage.getTotal());

        List<QuestionVO> questionVOs = questionPage.getRecords().stream()
                .map(question -> BeanUtil.copyProperties(question, QuestionVO.class)).toList();

        return ApiResponseUtil.success("获取问题列表成功", questionVOs, pagination);
    }

    @Override
    public ApiResponse<CreateQuestionVO> createQuestion(CreateQuestionBody createQuestionBody) {

        // 校验分类 Id 是否合法
        Category category = Db.getById(createQuestionBody.getCategoryId(), Category.class);
        if (category == null) {
            return ApiResponseUtil.error("分类 Id 非法");
        }

        Question question = BeanUtil.copyProperties(createQuestionBody, Question.class);
        question.setCreatedAt(LocalDateTime.now());
        question.setUpdatedAt(LocalDateTime.now());

        try {
            questionMapper.insert(question);
            return ApiResponseUtil.success("创建问题成功",  new CreateQuestionVO(question.getQuestionId()));
        } catch (Exception e) {
            return ApiResponseUtil.error("创建问题失败");
        }
    }

    @Override
    public ApiResponse<EmptyVO> updateQuestion(Long questionId, UpdateQuestionBody updateQuestionBody) {
        Question question = BeanUtil.copyProperties(updateQuestionBody, Question.class);
        question.setQuestionId(questionId);
        question.setUpdatedAt(LocalDateTime.now());
        // 更新问题
        try {
            questionMapper.updateById(question);
            return ApiResponseUtil.success("更新问题成功");
        } catch (Exception e) {
            return ApiResponseUtil.error("更新问题失败");
        }
    }

    @Override
    public ApiResponse<EmptyVO> deleteQuestion(Long questionId) {
        if (questionMapper.deleteById(questionId) > 0) {
            return ApiResponseUtil.success("删除问题成功");
        } else {
            return ApiResponseUtil.error("删除问题失败");
        }
    }

    // 同样是获取笔记列表，userGetQuestions 会携带用户是否完成该道题目的信息
    @Override
    public ApiResponse<List<QuestionUserVO>> userGetQuestions(QuestionQueryParam queryParams) {

        // 分页相关信息
        Page<Question> questionPage = getQuestionPage(queryParams);
        Pagination pagination = new Pagination(queryParams.getPage(), queryParams.getPageSize(), questionPage.getTotal());

        // 提取出 questionId
        List<Long> questionIds = questionPage.getRecords().stream().map(Question::getQuestionId).toList();

        // 存放用户完成的题目 Id 集合
        Set<Long> userFinishedQuestionIds;

        // 如果是登录状态，则查询出当前用户完成的题目 Id 集合
        if (UserContext.get().isLogin() && UserContext.get().getUserId() != null && CollectionUtil.isNotEmpty(questionIds)) {
            userFinishedQuestionIds = Db.lambdaQuery(Note.class)
                    .select(Note::getQuestionId)
                    .eq(Note::getAuthorId, UserContext.get().getUserId())
                    .in(Note::getQuestionId, questionIds)
                    .list()
                    .stream()
                    .map(Note::getQuestionId)
                    .collect(Collectors.toSet());
        } else {
            userFinishedQuestionIds = Collections.emptySet();
        }

        List<QuestionUserVO> questionUserVOs = questionPage.getRecords().stream().map(question -> {
            QuestionUserVO questionUserVO = new QuestionUserVO();
            QuestionUserVO.UserQuestionStatus userQuestionStatus = new QuestionUserVO.UserQuestionStatus();

            // 判断用户是否完成该道题目
            if (userFinishedQuestionIds.contains(question.getQuestionId())) {
                userQuestionStatus.setFinished(true);  // 用户完成了该道题目
            }

            BeanUtils.copyProperties(question, questionUserVO);

            // 设置用户完成状态
            questionUserVO.setUserQuestionStatus(userQuestionStatus);
            return questionUserVO;
        }).toList();

        return ApiResponseUtil.success("获取用户问题列表成功", questionUserVOs, pagination);
    }

    private Page<Question> getQuestionPage(QuestionQueryParam queryParams) {
        Page<Question> questionPage = new Page<>(queryParams.getPage(), queryParams.getPageSize());
        questionPage = lambdaQuery()
                .eq(queryParams.getCategoryId() != null, Question::getCategoryId, queryParams.getCategoryId())
                .orderBy(queryParams.getOrder() != null,
                        "asc".equals(queryParams.getOrder()),
                        getSortColumn(queryParams.getSort()))
                .page(questionPage);
        return questionPage;
    }

    private SFunction<Question, ?> getSortColumn(String sort) {
        if ("difficulty".equals(sort)) {
            return Question::getDifficulty;
        }

       return Question::getViewCount;
    }

    @Override
    public ApiResponse<QuestionNoteVO> userGetQuestion(Long questionId) {

        // 验证 question 是否存在
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            return ApiResponseUtil.error("questionId 非法");
        }

        QuestionNoteVO questionNoteVO = new QuestionNoteVO();
        QuestionNoteVO.UserNote userNote = new QuestionNoteVO.UserNote();

        // 如果是登录状态，则查询出当前用户笔记
        if (UserContext.get().isLogin() && UserContext.get().getUserId() != null) {
            Note note = Db.lambdaQuery(Note.class)
                    .eq(Note::getAuthorId, UserContext.get().getUserId())
                    .eq(Note::getQuestionId, questionId)
                    .one();
            if (note != null) {
                userNote.setFinished(true);
                BeanUtils.copyProperties(note, userNote);
            }
        }

        BeanUtils.copyProperties(question, questionNoteVO);
        questionNoteVO.setUserNote(userNote);

        // 增加问题的点击量
        // TODO: 有待优化
        lambdaUpdate().eq(Question::getQuestionId, questionId).setSql("view_count = view_count + 1").update();

        return ApiResponseUtil.success("获取问题成功", questionNoteVO);
    }

    @Override
    public ApiResponse<List<QuestionVO>> searchQuestions(SearchQuestionBody body) {
        String keyword = body.getKeyword();

        // TODO: 简单实现搜索问题功能，后续需要优化
        List<Question> questionList = questionMapper.findByKeyword(keyword);

        List<QuestionVO> questionVOList = questionList.stream().map(question -> {
            QuestionVO questionVO = new QuestionVO();
            BeanUtils.copyProperties(question, questionVO);
            return questionVO;
        }).toList();

        return ApiResponseUtil.success("搜索问题成功", questionVOList);
    }
}
