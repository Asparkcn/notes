package cc.aspark.contentservice.service.impl;

import cc.aspark.api.client.UserClient;
import cc.aspark.api.dto.statistic.DailyStatistics4Note;
import cc.aspark.api.dto.user.SimpleUserDTO;
import cc.aspark.common.context.UserContext;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.common.model.base.Pagination;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.contentservice.mapper.NoteMapper;
import cc.aspark.contentservice.model.base.UserActions;
import cc.aspark.contentservice.model.dto.note.CreateNoteRequest;
import cc.aspark.contentservice.model.dto.note.NoteQueryParams;
import cc.aspark.contentservice.model.dto.note.UpdateNoteRequest;
import cc.aspark.contentservice.model.entity.CollectionNote;
import cc.aspark.contentservice.model.entity.Note;
import cc.aspark.contentservice.model.entity.Question;
import cc.aspark.contentservice.model.vo.category.CategoryVO;
import cc.aspark.contentservice.model.vo.note.*;
import cc.aspark.contentservice.service.CategoryService;
import cc.aspark.contentservice.service.CounterService;
import cc.aspark.contentservice.service.NoteBloomFilterService;
import cc.aspark.contentservice.service.NoteService;
import cc.aspark.contentservice.service.QuestionService;
import cc.aspark.contentservice.utils.MarkdownUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoteServiceImpl extends ServiceImpl<NoteMapper, Note>
        implements NoteService {

    private final NoteMapper noteMapper;
    private final CounterService counterService;
    private final QuestionService questionService;
    private final CategoryService categoryService;
    private final UserClient userClient;
    private final RedissonClient redissonClient;
    private final NoteBloomFilterService noteBloomFilterService;
    private static final String COLLECTION_NOTE_IDS = "collection:note_ids:";
    private static final String NOTE_QUERY_CACHE = "note:query:";
    private static final String NOTE_QUERY_LOCK = "note:query:lock:";
    private static final Long NOTE_QUERY_CACHE_TTL_SECONDS = 300L;

    @Override
    public ApiResponse<List<NoteVO>> getNotes(NoteQueryParams params) {
        Page<Note> noteContentPage = loadNotesFromCache(params);
        Pagination pagination = new Pagination(params.getPage(), params.getPageSize(), noteContentPage.getTotal());

        // 从 笔记列表 中提取 questionIds 和 authorIds，并去重
        List<Long> questionIds = noteContentPage.getRecords().stream().map(Note::getQuestionId).distinct().toList();
        List<Long> authorIds = noteContentPage.getRecords().stream().map(Note::getAuthorId).distinct().toList();
        List<Long> noteIds = noteContentPage.getRecords().stream().map(Note::getNoteId).toList();

        // 笔记的作者信息
        Map<Long, SimpleUserDTO> authorMap = userClient.getUserMapByIds(authorIds).getData();
        // 笔记的问题信息
        Map<Long, Question> questionMapByIds = questionService.getQuestionMapByIds(questionIds);

        // 当前登录用户点赞的笔记列表和收藏的笔记列表
        Map<Long, UserActions> userActionsMap;

        // 如果是登录状态，则对当前查询的笔记列表进行是否点赞过 / 收藏过的判断
        if (UserContext.get().isLogin() && UserContext.get().getUserId() != null && CollectionUtil.isNotEmpty(noteIds)) {
            Long currentUserId = UserContext.get().getUserId();
            userActionsMap = counterService.batchGetUserActions(noteIds, currentUserId);
        } else {  // 未登录状态直接设置为空集合
            userActionsMap = Collections.emptyMap();
        }

        // 用户的点赞信息
        // 用户的收藏信息
        try {
            List<NoteVO> noteVOs = noteContentPage.getRecords().stream().map(note -> {
                NoteVO noteVO = BeanUtil.copyProperties(note, NoteVO.class);
                // 填充作者信息
                SimpleUserDTO author = authorMap.get(note.getAuthorId());
                if (author != null) {
                    NoteVO.SimpleAuthorVO authorVO = BeanUtil.copyProperties(author, NoteVO.SimpleAuthorVO.class);
                    noteVO.setAuthor(authorVO);
                }

                // 填充问题信息
                Question question = questionMapByIds.get(note.getQuestionId());
                if (question != null) {
                    NoteVO.SimpleQuestionVO questionVO = BeanUtil.copyProperties(question, NoteVO.SimpleQuestionVO.class);
                    noteVO.setQuestion(questionVO);
                }

                // 填充用户行为信息
                NoteVO.UserActionsVO userActionsVO = BeanUtil.copyProperties(userActionsMap.get(note.getNoteId()), NoteVO.UserActionsVO.class);

                // 处理笔记内容折叠内容
                if (MarkdownUtil.needCollapsed(note.getContent())) {
                    noteVO.setNeedCollapsed(true);
                    noteVO.setDisplayContent(MarkdownUtil.extractIntroduction(note.getContent()));
                } else {
                    noteVO.setNeedCollapsed(false);
                }

                noteVO.setUserActions(userActionsVO);
                return noteVO;
            }).toList();

            return ApiResponseUtil.success("获取笔记列表成功", noteVOs, pagination);
        } catch (Exception e) {
            log.error(e.getMessage(), Arrays.toString(e.getStackTrace()));
            return ApiResponseUtil.error("获取笔记列表失败");
        }
    }

    private Page<Note> loadNotesFromCache(NoteQueryParams params) {
        if (!noteBloomFilterService.mightContain(params)) {
            return new Page<>(params.getPage(), params.getPageSize(), 0);
        }
        String key = buildQueryCacheKey(params);
        RBucket<Page<Note>> bucket = redissonClient.getBucket(key);
        Page<Note> cache = getCachedNotePage(bucket, params);
        if (cache != null) {
            return cache;
        }

        RLock lock = redissonClient.getLock(NOTE_QUERY_LOCK + key);
        boolean locked = false;
        try {
            locked = lock.tryLock(300, 5, TimeUnit.SECONDS);
            if (locked) {
                cache = getCachedNotePage(bucket, params);
                if (cache != null) {
                    return cache;
                }
                return loadNotesFromDB(params);
            }

            return waitAndReadCache(bucket, params);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return loadNotesFromDB(params);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private Page<Note> getCachedNotePage(RBucket<Page<Note>> bucket, NoteQueryParams params) {
        Page<Note> cache = bucket.get();
        if (cache != null) {
            return cache;
        }
        if (bucket.isExists()) {
            return new Page<>(params.getPage(), params.getPageSize(), 0);
        }
        return null;
    }

    private Page<Note> waitAndReadCache(RBucket<Page<Note>> bucket, NoteQueryParams params) throws InterruptedException {
        for (int i = 0; i < 3; i++) {
            TimeUnit.MILLISECONDS.sleep(100);
            Page<Note> cache = getCachedNotePage(bucket, params);
            if (cache != null) {
                return cache;
            }
        }
        return loadNotesFromDB(params);
    }

    private Page<Note> loadNotesFromDB(NoteQueryParams params) {
        Page<Note> noteContentPage = new Page<>(params.getPage(), params.getPageSize());
        List<Long> noteIdsInCollection = new ArrayList<>();
        if (params.getCollectionId() != null) {
            // 获得收藏夹内所有笔记的ID
            noteIdsInCollection = loadNoteIdsInCollection(params.getCollectionId());
        }

        LambdaQueryChainWrapper<Note> wrapper = lambdaQuery()
                .select(Note::getNoteId, Note::getAuthorId, Note::getQuestionId, Note::getContent)
                .eq(params.getQuestionId() != null, Note::getQuestionId, params.getQuestionId())
                .eq(params.getAuthorId() != null, Note::getAuthorId, params.getAuthorId())
                .in(CollectionUtil.isNotEmpty(noteIdsInCollection), Note::getNoteId, noteIdsInCollection)
                .orderBy(params.getOrder() != null, "asc".equals(params.getOrder()), getSortColumn(params.getSort()));


        if (params.getRecentDays() != null) {
            wrapper.ge(Note::getCreatedAt, LocalDateTime.of(LocalDate.now().minusDays(params.getRecentDays()), LocalTime.MIN));
        }

        noteContentPage = wrapper.page(noteContentPage);

        // 缓存查询结果
        String key = buildQueryCacheKey(params);
        RBucket<Object> bucket = redissonClient.getBucket(key);
        if (noteContentPage.getTotal() > 0) {
            bucket.setAsync(noteContentPage, NOTE_QUERY_CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } else {
            bucket.setAsync(null,  NOTE_QUERY_CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        }

        return noteContentPage;
    }

    private String buildQueryCacheKey(NoteQueryParams params) {
        // 将查询参数序列化为缓存key
        StringBuilder key = new StringBuilder();
        key.append("page:").append(params.getPage());
        key.append(":size:").append(params.getPageSize());

        if (params.getQuestionId() != null) {
            key.append(":qid:").append(params.getQuestionId());
        }
        if (params.getAuthorId() != null) {
            key.append(":aid:").append(params.getAuthorId());
        }
        if (params.getCollectionId() != null) {
            key.append(":cid:").append(params.getCollectionId());
        }
        if (params.getRecentDays() != null) {
            key.append(":days:").append(params.getRecentDays());
        }
        if (params.getSort() != null) {
            key.append(":sort:").append(params.getSort());
        }
        if (params.getOrder() != null) {
            key.append(":order:").append(params.getOrder());
        }

        // 使用MD5避免key过长
        return NOTE_QUERY_CACHE + DigestUtils.md5Hex(key.toString());
    }

    @SuppressWarnings("unchecked")
    private List<Long> loadNoteIdsInCollection(Long collectionId) {
        List<Long> noteIdsInCollection;
        String key = COLLECTION_NOTE_IDS + collectionId;
        RBucket<Object> bucket = redissonClient.getBucket(key);
        Object noteIdsInCollectionObj = bucket.get();

        if (noteIdsInCollectionObj instanceof List) {
            return (List<Long>) noteIdsInCollectionObj;
        } else {
            noteIdsInCollection = Db.lambdaQuery(CollectionNote.class)
                    .select(CollectionNote::getNoteId)
                    .eq(CollectionNote::getCollectionId, collectionId)
                    .list()
                    .stream()
                    .map(CollectionNote::getNoteId).distinct().toList();
            if (CollectionUtil.isEmpty(noteIdsInCollection)) {
                noteIdsInCollection = Collections.emptyList();
            }
            bucket.setAsync(noteIdsInCollection);
            return noteIdsInCollection;
        }
    }

    private SFunction<Note, ?> getSortColumn(String sort) {
        if ("create".equals(sort)) {
            return Note::getCreatedAt;
        }
        return Note::getUpdatedAt;
    }

    @Override
    public ApiResponse<CreateNoteVO> createNote(CreateNoteRequest request) {
        Long userId = UserContext.get().getUserId();
        Long questionId = request.getQuestionId();

        // 判断问题指定的问题是否存在
        Question question = questionService.getById(questionId);

        if (question == null) {  // 对应的问题不存在
            return ApiResponseUtil.error("questionId 对应的问题不存在");
        }

        Note note = BeanUtil.copyProperties(request, Note.class);
        note.setAuthorId(userId);
        note.setCreatedAt(LocalDateTime.now());
        note.setUpdatedAt(LocalDateTime.now());

        try {
            noteMapper.insert(note);
            noteBloomFilterService.addNote(note);
            return ApiResponseUtil.success("创建笔记成功", new CreateNoteVO(note.getNoteId()));
        } catch (Exception e) {
            return ApiResponseUtil.error("创建笔记失败");
        }
    }

    @Override
    public ApiResponse<EmptyVO> updateNote(Long noteId, UpdateNoteRequest request) {

        Long userId = UserContext.get().getUserId();

        // 查询笔记
        Note note = noteMapper.selectById(noteId);
        if (note == null) {
            return ApiResponseUtil.error("笔记不存在");
        }

        if (!Objects.equals(userId, note.getAuthorId())) {
            return ApiResponseUtil.error("没有权限修改别人的笔记");
        }

        try {
            note.setContent(request.getContent());
            note.setUpdatedAt(LocalDateTime.now());
            noteMapper.updateById(note);
            return ApiResponseUtil.success("更新笔记成功");
        } catch (Exception e) {
            return ApiResponseUtil.error("更新笔记失败");
        }
    }

    @Override
    public ApiResponse<EmptyVO> deleteNote(Long noteId) {

        Long userId = UserContext.get().getUserId();

        Note note = noteMapper.selectById(noteId);

        if (note == null) {
            return ApiResponseUtil.error("笔记不存在");
        }

        if (!Objects.equals(userId, note.getAuthorId())) {
            // 没有权限删除别人的笔记
            return ApiResponseUtil.error("没有权限删除别人的笔记");
        }

        try {
            noteMapper.deleteById(noteId);
            return ApiResponseUtil.success("删除笔记成功");
        } catch (Exception e) {
            return ApiResponseUtil.error("删除笔记失败");
        }
    }

    // 下载笔记
    @Override
    public ApiResponse<DownloadNoteVO> downloadNote() {

        Long userId = UserContext.get().getUserId();

        // 1. 获取所有笔记, 并按问题分组
        Map<Long, Note> questionNoteMap = lambdaQuery()
                .eq(Note::getAuthorId, userId)
                .list()
                .stream()
                .collect(Collectors.toMap(Note::getQuestionId, note -> note));

        if (questionNoteMap.isEmpty()) {
            return ApiResponseUtil.error("不存在任何笔记");
        }

        // 2. 批量获取问题信息并按分类分组
        Map<Long, List<Question>> categoryQuestionMap  = questionService
                .listByIds(questionNoteMap.keySet())
                .stream()
                .collect(Collectors.groupingBy(Question::getCategoryId));

        // 获取分类树, 并创建 markdown 文件
        List<CategoryVO> categoryTree = categoryService.buildCategoryTree();
        StringBuilder markdownContent = new StringBuilder();

        for (CategoryVO categoryVO : categoryTree) {

            boolean hasTopLevelToc = false;

            if (categoryVO.getChildren().isEmpty()) {
                continue;
            }

            for (CategoryVO.ChildrenCategoryVO childrenCategoryVO : categoryVO.getChildren()) {

                boolean hasSubLevelToc = false;
                Long categoryId = childrenCategoryVO.getCategoryId();

                // 用户在该分类下的笔记对应的所有问题
                List<Question> categoryQuestionList = categoryQuestionMap.get(categoryId);

                if (CollectionUtil.isEmpty(categoryQuestionList)) {
                    continue;
                }

                for (Question question : categoryQuestionList) {

                    if (!hasTopLevelToc) {  // 设置一级标题
                        markdownContent.append("# ").append(categoryVO.getName()).append("\n");
                        hasTopLevelToc = true;
                    }

                    if (!hasSubLevelToc) {  // 设置二级标题
                        markdownContent.append("## ").append(childrenCategoryVO.getName()).append("\n");
                        hasSubLevelToc = true;
                    }

                    markdownContent.append("### [")
                            .append(question.getTitle())
                            .append("]")
                            .append("(https://notes.kamacoder.com/questions/")
                            .append(question.getQuestionId())
                            .append(")\n");

                    Note note = questionNoteMap.get(question.getQuestionId());

                    markdownContent.append(note.getContent()).append("\n");
                }
            }
        }

        return ApiResponseUtil.success("生成笔记成功", new DownloadNoteVO(markdownContent.toString()));
    }

    @Override
    public ApiResponse<List<NoteRankListItem>> submitNoteRank() {
        return ApiResponseUtil.success("获取笔记排行榜成功", noteMapper.submitNoteRank());
    }

    @Override
    public ApiResponse<List<NoteHeatMapItem>> submitNoteHeatMap() {
        Long userId = UserContext.get().getUserId();
        return ApiResponseUtil.success("获取笔记热力图成功", noteMapper.submitNoteHeatMap(userId));
    }

    @Override
    public ApiResponse<Top3Count> submitNoteTop3Count() {
        Long userId = UserContext.get().getUserId();
        Top3Count top3Count = noteMapper.submitNoteTop3Count(userId);
        return ApiResponseUtil.success("获取笔记top3成功", top3Count);
    }

    @Override
    public ApiResponse<EmptyVO> collectNote(Long noteId) {
        lambdaUpdate()
                .eq(Note::getNoteId, noteId)
                .setSql("collect_count = collect_count + 1")
                .update();
        return ApiResponseUtil.success("success");
    }

    @Override
    public ApiResponse<EmptyVO> unCollectNote(Long noteId) {
        lambdaUpdate()
                .eq(Note::getNoteId, noteId)
                .ge(Note::getCollectCount, 0)
                .setSql("collect_count = collect_count - 1")
                .update();
        return ApiResponseUtil.success("success");
    }

    @Override
    public ApiResponse<DailyStatistics4Note> getNoteStatistics() {
        DailyStatistics4Note dailyStatistics4Note = new DailyStatistics4Note();
        dailyStatistics4Note.setTotalNoteCount(noteMapper.getTotalNoteCount());
        dailyStatistics4Note.setTodayNoteCount(noteMapper.getTodayNoteCount());
        dailyStatistics4Note.setTodaySubmitNoteUserCount(noteMapper.getTodaySubmitNoteUserCount());
        return ApiResponseUtil.success("success", dailyStatistics4Note);
    }
}
