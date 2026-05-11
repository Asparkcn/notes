package cc.aspark.contentservice.service.impl;

import cc.aspark.contentservice.model.base.NoteStats;
import cc.aspark.contentservice.model.base.UserActions;
import cc.aspark.contentservice.model.entity.Collection;
import cc.aspark.contentservice.model.entity.CollectionNote;
import cc.aspark.contentservice.model.entity.Note;
import cc.aspark.contentservice.model.entity.NoteLike;
import cc.aspark.contentservice.service.CounterService;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBatch;
import org.redisson.api.RFuture;
import org.redisson.api.RedissonClient;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CounterServiceImpl implements CounterService {

    private final RedissonClient redissonClient;
    private final StringRedisTemplate stringRedisTemplate;
    private TaskExecutor taskExecutor;
    private static final String NOTE_LIKE_COUNT_KEY = "note:like_count:";
    private static final String NOTE_COMMENT_COUNT_KEY = "note:comment_count:";
    private static final String NOTE_COLLECT_COUNT_KEY = "note:collect_count:";
    private static final String NOTE_USER_LIKE_KEY = "note:user_like:";
    private static final String NOTE_USER_COLLECT_KEY = "note:user_collect:";

    // 点赞操作
    public boolean toggleLike(Long noteId, Long userId) {
        String userLikeKey = NOTE_USER_LIKE_KEY + noteId + ":" + userId;
        String countKey = NOTE_LIKE_COUNT_KEY + noteId;

        Object isLikedObj = redissonClient.getBucket(userLikeKey).get();
        Boolean isLiked = isLikedObj instanceof  Boolean ? (Boolean) isLikedObj : null;
        if (isLiked == null) {
            Map<Long, Boolean> dbLikeStatus = loadNoteLikeStatusFromDB(List.of(noteId), userId);
            isLiked = dbLikeStatus.get(noteId);
        }

        if (Boolean.TRUE.equals(isLiked)) {
            // 取消点赞
            redissonClient.getBucket(userLikeKey).setAsync(false, 30, TimeUnit.DAYS);
            redissonClient.getAtomicLong(countKey).decrementAndGetAsync();
            return false;
        } else {
            redissonClient.getBucket(userLikeKey).setAsync(true, 30, TimeUnit.DAYS);
            redissonClient.getAtomicLong(countKey).incrementAndGetAsync();
            return true;
        }
    }

    // 收藏
    public boolean toggleCollect(Long noteId, Long userId) {
        String userCollectKey = NOTE_USER_COLLECT_KEY + noteId + ":" + userId;
        String countKey = NOTE_COLLECT_COUNT_KEY + noteId;

        Object isCollectObj = redissonClient.getBucket(userCollectKey).get();
        Boolean isCollect = isCollectObj instanceof  Boolean ? (Boolean) isCollectObj : null;
        if (isCollect == null) {
            Map<Long, Boolean> dbCollectStatus = loadNoteCollectStatusFromDB(List.of(noteId), userId);
            isCollect = dbCollectStatus.get(noteId);
        }

        if (Boolean.TRUE.equals(isCollect)) {
            // 取消点赞
            redissonClient.getBucket(userCollectKey).setAsync(false, 30, TimeUnit.DAYS);
            redissonClient.getAtomicLong(countKey).decrementAndGetAsync();
            return false;
        } else {
            redissonClient.getBucket(userCollectKey).setAsync(true, 30, TimeUnit.DAYS);
            redissonClient.getAtomicLong(countKey).incrementAndGetAsync();
            return true;
        }
    }



    public Map<Long, NoteStats> batchGetStats(List<Long> noteIds) {
        if (CollectionUtil.isEmpty(noteIds)) {
            return Collections.emptyMap();
        }

        List<String> likeKeys = noteIds.stream().map(id -> NOTE_LIKE_COUNT_KEY + id).toList();
        List<String> collectKeys = noteIds.stream().map(id -> NOTE_COLLECT_COUNT_KEY + id).toList();
        List<String> commentKeys = noteIds.stream().map(id -> NOTE_COMMENT_COUNT_KEY + id).toList();

        List<String> likeCounts = stringRedisTemplate.opsForValue().multiGet(likeKeys);
        List<String> collectCounts = stringRedisTemplate.opsForValue().multiGet(collectKeys);
        List<String> commentCounts = stringRedisTemplate.opsForValue().multiGet(commentKeys);


        if (likeCounts == null || collectCounts == null || commentCounts == null) {
            log.error("批量查询笔记统计数据出现异常");
            // 尝试从数据库载入
            return loadStatsFromDB(noteIds);
        }

        Map<Long, NoteStats> result = new HashMap<>();
        List<Long> missingIds = new ArrayList<>();

        for (int i = 0; i < noteIds.size(); i++) {
            Long noteId = noteIds.get(i);
            String likeCount = likeCounts.get(i);
            String collectCount = collectCounts.get(i);
            String commentCount = commentCounts.get(i);

            if (likeCount != null && collectCount != null && commentCount != null) {
                NoteStats noteStats = new NoteStats();
                noteStats.setLikeCount(Integer.parseInt(likeCount));
                noteStats.setCollectCount(Integer.parseInt(collectCount));
                noteStats.setCommentCount(Integer.parseInt(commentCount));
                result.put(noteId, noteStats);
            } else {
                missingIds.add(noteId);
            }
        }

        if (CollectionUtil.isNotEmpty(missingIds)) {
            Map<Long, NoteStats> dbStats = loadStatsFromDB(missingIds);
            result.putAll(dbStats);
        }

        return result;
    }

    // 批量从数据库加载统计数据
    private Map<Long, NoteStats> loadStatsFromDB(List<Long> noteIds) {
        List<Note> noteList = Db.lambdaQuery(Note.class)
                .select(Note::getNoteId, Note::getLikeCount, Note::getCollectCount, Note::getCommentCount)
                .in(Note::getNoteId, noteIds)
                .list();

        RBatch batch = redissonClient.createBatch();
        Map<Long, NoteStats> result = new HashMap<>();

        noteList.forEach(note -> {
            Long noteId = note.getNoteId();
            Integer likeCount = note.getLikeCount();
            Integer collectCount = note.getCollectCount();
            Integer commentCount = note.getCommentCount();
            NoteStats noteStats = new NoteStats(likeCount, collectCount, commentCount);
            result.put(noteId, noteStats);

            batch.getBucket(NOTE_LIKE_COUNT_KEY + noteId).setAsync(likeCount, 30, TimeUnit.DAYS);
            batch.getBucket(NOTE_COLLECT_COUNT_KEY + noteId).setAsync(collectCount, 30, TimeUnit.DAYS);
            batch.getBucket(NOTE_COMMENT_COUNT_KEY + noteId).setAsync(commentCount, 30, TimeUnit.DAYS);
        });
        batch.execute();
        return result;
    }

    public Map<Long, UserActions> batchGetUserActions(List<Long> noteIds, Long userId) {
        if (CollectionUtil.isEmpty(noteIds)) {
            return Collections.emptyMap();
        }

        RBatch batch = redissonClient.createBatch();
        Map<Long, RFuture<Object>> likeFutures = new HashMap<>();
        Map<Long, RFuture<Object>> collectFutures = new HashMap<>();

        noteIds.forEach(noteId -> {
            String userLikeKey = NOTE_USER_LIKE_KEY + noteId + ":" + userId;
            String userCollectKey = NOTE_USER_COLLECT_KEY + noteId + ":" + userId;
            likeFutures.put(noteId, batch.getBucket(userLikeKey).getAsync());
            collectFutures.put(noteId, batch.getBucket(userCollectKey).getAsync());
        });

        batch.execute();

        Map<Long, UserActions> result = new HashMap<>();
        List<Long> missingLikeIds = new ArrayList<>();
        List<Long> missingCollectIds = new ArrayList<>();
        
        noteIds.forEach(noteId -> {
            try {
                Object likeObj = likeFutures.get(noteId).get();
                Object collectObj = collectFutures.get(noteId).get();

                Boolean isLiked = likeObj instanceof Boolean ? (Boolean) likeObj : null;
                Boolean isCollected = collectObj instanceof Boolean ? (Boolean) collectObj : null;

                UserActions actions = new UserActions();

                if (isLiked != null) {
                    actions.setLiked(isLiked);
                } else {
                    actions.setLiked(false);
                    missingLikeIds.add(noteId);
                }

                if (isCollected != null) {
                    actions.setCollected(isCollected);
                } else {
                    actions.setCollected(false);
                    missingCollectIds.add(noteId);
                }

                result.put(noteId, actions);
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            }
        });

        // 填充缺失数据
        if (CollectionUtil.isNotEmpty(missingLikeIds)) {
            Map<Long, Boolean> dbLikeStatus = loadNoteLikeStatusFromDB(missingCollectIds, userId);
            missingLikeIds.forEach(noteId -> {
                UserActions userActions = result.get(noteId);
                Boolean isLiked = dbLikeStatus.get(noteId);

                if (userActions != null) {
                    userActions.setLiked(isLiked != null ? isLiked : false);
                }
            });
        }

        if (CollectionUtil.isNotEmpty(missingCollectIds)) {
            Map<Long, Boolean> dbCollectionStatus = loadNoteCollectStatusFromDB(missingCollectIds, userId);
            missingCollectIds.forEach(noteId -> {
                UserActions userActions = result.get(noteId);
                Boolean isCollected = dbCollectionStatus.get(noteId);

                if (userActions != null) {
                    userActions.setCollected(isCollected != null ? isCollected : false);
                }
            });
        }
        return result;
    }

    private Map<Long, Boolean> loadNoteLikeStatusFromDB(List<Long> noteIds, Long userId) {
        Set<Long> userLikeNoteIds = Db.lambdaQuery(NoteLike.class)
                .select(NoteLike::getNoteId)
                .in(NoteLike::getNoteId, noteIds)
                .eq(NoteLike::getUserId, userId)
                .list().stream().map(NoteLike::getNoteId).collect(Collectors.toSet());

        Map<Long, Boolean> result = new HashMap<>();
        RBatch batch = redissonClient.createBatch();
        noteIds.forEach(noteId -> {
            boolean isLiked = userLikeNoteIds.contains(noteId);
            result.put(noteId, isLiked);
            String userLikeKey = NOTE_USER_LIKE_KEY + noteId + ":" + userId;
            batch.getBucket(userLikeKey).setAsync(isLiked, 30, TimeUnit.DAYS);
        });
        batch.execute();
        return result;
    }

    private Map<Long, Boolean> loadNoteCollectStatusFromDB(List<Long> noteIds, Long userId) {
        Set<Long> userCollectionIds = Db.lambdaQuery(Collection.class)
                .select(Collection::getCollectionId)
                .eq(Collection::getCreatorId, userId)
                .list().stream().map(Collection::getCollectionId).collect(Collectors.toSet());

        Set<Long> userCollectionNoteIds = Db.lambdaQuery(CollectionNote.class)
                .select(CollectionNote::getNoteId)
                .in(CollectionNote::getNoteId, noteIds)
                .in(CollectionNote::getCollectionId, userCollectionIds)
                .list().stream().map(CollectionNote::getNoteId).collect(Collectors.toSet());

        Map<Long, Boolean> result = new HashMap<>();
        RBatch batch = redissonClient.createBatch();
        noteIds.forEach(noteId -> {
            boolean isCollected = userCollectionNoteIds.contains(noteId);
            result.put(noteId, isCollected);
            String userCollectKey = NOTE_USER_COLLECT_KEY + noteId + ":" + userId;
            batch.getBucket(userCollectKey).setAsync(isCollected, 30, TimeUnit.DAYS);
        });
        batch.execute();
        return result;
    }
}


//@Service
//@Slf4j
//public class NoteCounterService {
//
//    @Autowired
//    private RedisTemplate<String, String> redisTemplate;
//
//    @Autowired
//    private NoteRepository noteRepository;
//
//    @Autowired
//    private TaskExecutor taskExecutor;
//
//    private static final String LIKE_COUNT_KEY = "note:like_count:";
//    private static final String COMMENT_COUNT_KEY = "note:comment_count:";
//    private static final String COLLECT_COUNT_KEY = "note:collect_count:";
//    private static final String USER_LIKE_KEY = "user:like:";
//    private static final String USER_COLLECT_KEY = "user:collect:";
//
//    // 点赞操作
//    public boolean toggleLike(Long noteId, Long userId) {
//        String userLikeKey = USER_LIKE_KEY + userId + ":" + noteId;
//        String countKey = LIKE_COUNT_KEY + noteId;
//
//        Boolean isLiked = redisTemplate.hasKey(userLikeKey);
//
//        if (Boolean.TRUE.equals(isLiked)) {
//            // 取消点赞
//            redisTemplate.delete(userLikeKey);
//            redisTemplate.opsForValue().decrement(countKey);
//
//            // 异步更新数据库
//            asyncUpdateLikeCount(noteId, -1);
//            return false;
//        } else {
//            // 点赞
//            redisTemplate.opsForValue().set(userLikeKey, "1", Duration.ofDays(30));
//            redisTemplate.opsForValue().increment(countKey);
//
//            // 异步更新数据库
//            asyncUpdateLikeCount(noteId, 1);
//            return true;
//        }
//    }
//
//    // 获取点赞数
//    public Integer getLikeCount(Long noteId) {
//        String countKey = LIKE_COUNT_KEY + noteId;
//        String count = redisTemplate.opsForValue().get(countKey);
//
//        if (count == null) {
//            // 缓存未命中，从数据库初始化
//            initializeCountFromDB(noteId);
//            count = redisTemplate.opsForValue().get(countKey);
//        }
//
//        return count != null ? Integer.parseInt(count) : 0;
//    }
//
//    // 批量获取统计数据
//    public Map<Long, NoteStats> batchGetStats(List<Long> noteIds) {
//        if (noteIds.isEmpty()) {
//            return Collections.emptyMap();
//        }
//
//        // 批量获取Redis中的计数
//        List<String> likeKeys = noteIds.stream()
//                .map(id -> LIKE_COUNT_KEY + id)
//                .collect(Collectors.toList());
//        List<String> commentKeys = noteIds.stream()
//                .map(id -> COMMENT_COUNT_KEY + id)
//                .collect(Collectors.toList());
//        List<String> collectKeys = noteIds.stream()
//                .map(id -> COLLECT_COUNT_KEY + id)
//                .collect(Collectors.toList());
//
//        List<String> likeCounts = redisTemplate.opsForValue().multiGet(likeKeys);
//        List<String> commentCounts = redisTemplate.opsForValue().multiGet(commentKeys);
//        List<String> collectCounts = redisTemplate.opsForValue().multiGet(collectKeys);
//
//        Map<Long, NoteStats> result = new HashMap<>();
//        List<Long> missingIds = new ArrayList<>();
//
//        for (int i = 0; i < noteIds.size(); i++) {
//            Long noteId = noteIds.get(i);
//            String likeCount = likeCounts.get(i);
//            String commentCount = commentCounts.get(i);
//            String collectCount = collectCounts.get(i);
//
//            if (likeCount != null && commentCount != null && collectCount != null) {
//                NoteStats stats = new NoteStats();
//                stats.setLikeCount(Integer.parseInt(likeCount));
//                stats.setCommentCount(Integer.parseInt(commentCount));
//                stats.setCollectCount(Integer.parseInt(collectCount));
//                result.put(noteId, stats);
//            } else {
//                missingIds.add(noteId);
//            }
//        }
//
//        // 对于缓存未命中的，从数据库查询并缓存
//        if (!missingIds.isEmpty()) {
//            Map<Long, NoteStats> dbStats = loadStatsFromDB(missingIds);
//            result.putAll(dbStats);
//        }
//
//        return result;
//    }
//
//    // 检查用户是否已点赞
//    public boolean isUserLiked(Long noteId, Long userId) {
//        String userLikeKey = USER_LIKE_KEY + userId + ":" + noteId;
//        return Boolean.TRUE.equals(redisTemplate.hasKey(userLikeKey));
//    }
//
//    // 批量检查用户行为
//    public Map<Long, UserActions> batchGetUserActions(List<Long> noteIds, Long userId) {
//        if (userId == null || noteIds.isEmpty()) {
//            return Collections.emptyMap();
//        }
//
//        List<String> likeKeys = noteIds.stream()
//                .map(id -> USER_LIKE_KEY + userId + ":" + id)
//                .collect(Collectors.toList());
//        List<String> collectKeys = noteIds.stream()
//                .map(id -> USER_COLLECT_KEY + userId + ":" + id)
//                .collect(Collectors.toList());
//
//        List<Boolean> likeResults = redisTemplate.hasKey(likeKeys.toArray(new String[0]));
//        List<Boolean> collectResults = redisTemplate.hasKey(collectKeys.toArray(new String[0]));
//
//        Map<Long, UserActions> result = new HashMap<>();
//        for (int i = 0; i < noteIds.size(); i++) {
//            UserActions actions = new UserActions();
//            actions.setIsLiked(Boolean.TRUE.equals(likeResults.get(i)));
//            actions.setIsCollected(Boolean.TRUE.equals(collectResults.get(i)));
//            result.put(noteIds.get(i), actions);
//        }
//
//        return result;
//    }
//
//    // 从数据库初始化计数到Redis
//    private void initializeCountFromDB(Long noteId) {
//        NoteStats stats = noteRepository.findStatsById(noteId);
//        if (stats != null) {
//            redisTemplate.opsForValue().set(LIKE_COUNT_KEY + noteId,
//                    String.valueOf(stats.getLikeCount()), Duration.ofHours(24));
//            redisTemplate.opsForValue().set(COMMENT_COUNT_KEY + noteId,
//                    String.valueOf(stats.getCommentCount()), Duration.ofHours(24));
//            redisTemplate.opsForValue().set(COLLECT_COUNT_KEY + noteId,
//                    String.valueOf(stats.getCollectCount()), Duration.ofHours(24));
//        }
//    }
//
//    // 批量从数据库加载统计数据
//    private Map<Long, NoteStats> loadStatsFromDB(List<Long> noteIds) {
//        List<NoteStats> statsList = noteRepository.findStatsByIds(noteIds);
//        Map<Long, NoteStats> result = new HashMap<>();
//
//        for (NoteStats stats : statsList) {
//            // 缓存到Redis
//            redisTemplate.opsForValue().set(LIKE_COUNT_KEY + stats.getNoteId(),
//                    String.valueOf(stats.getLikeCount()), Duration.ofHours(24));
//            redisTemplate.opsForValue().set(COMMENT_COUNT_KEY + stats.getNoteId(),
//                    String.valueOf(stats.getCommentCount()), Duration.ofHours(24));
//            redisTemplate.opsForValue().set(COLLECT_COUNT_KEY + stats.getNoteId(),
//                    String.valueOf(stats.getCollectCount()), Duration.ofHours(24));
//
//            result.put(stats.getNoteId(), stats);
//        }
//
//        return result;
//    }
//
//    // 异步更新数据库
//    private void asyncUpdateLikeCount(Long noteId, int delta) {
//        taskExecutor.execute(() -> {
//            try {
//                // 获取当前Redis中的计数
//                Integer currentCount = getLikeCount(noteId);
//                // 更新数据库
//                noteRepository.updateLikeCount(noteId, currentCount);
//
//                // 清除相关列表缓存
//                clearRelatedCache(noteId);
//            } catch (Exception e) {
//                log.error("异步更新点赞数失败, noteId: {}", noteId, e);
//            }
//        });
//    }
//
//    // 清除相关缓存
//    private void clearRelatedCache(Long noteId) {
//        // 清除笔记列表缓存
//        Set<String> keys = redisTemplate.keys("notes:list:*");
//        if (keys != null && !keys.isEmpty()) {
//            redisTemplate.delete(keys);
//        }
//    }
//}