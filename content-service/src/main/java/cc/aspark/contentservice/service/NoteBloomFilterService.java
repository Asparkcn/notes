package cc.aspark.contentservice.service;

import cc.aspark.contentservice.mapper.CollectionMapper;
import cc.aspark.contentservice.mapper.NoteMapper;
import cc.aspark.contentservice.model.dto.note.NoteQueryParams;
import cc.aspark.contentservice.model.entity.Collection;
import cc.aspark.contentservice.model.entity.Note;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@Order(200)
@RequiredArgsConstructor
public class NoteBloomFilterService implements CommandLineRunner {

    private static final String FILTER_NAME = "note:query:bloom";
    private static final long EXPECTED_INSERTIONS = 1_000_000L;
    private static final double FALSE_PROBABILITY = 0.01D;
    private static final String NOTE_PREFIX = "note:";
    private static final String QUESTION_PREFIX = "question:";
    private static final String AUTHOR_PREFIX = "author:";
    private static final String COLLECTION_PREFIX = "collection:";

    private final RedissonClient redissonClient;
    private final NoteMapper noteMapper;
    private final CollectionMapper collectionMapper;

    @Override
    public void run(String... args) {
        try {
            RBloomFilter<String> bloomFilter = bloomFilter();
            bloomFilter.tryInit(EXPECTED_INSERTIONS, FALSE_PROBABILITY);
            initNoteRelatedKeys(bloomFilter);
            initCollectionKeys(bloomFilter);
            log.info("笔记查询布隆过滤器初始化完成, count={}", bloomFilter.count());
        } catch (Exception e) {
            log.warn("笔记查询布隆过滤器初始化失败，将降级为直接查询数据库", e);
        }
    }

    public boolean mightContain(NoteQueryParams params) {
        try {
            RBloomFilter<String> bloomFilter = bloomFilter();
            if (params.getQuestionId() != null && !bloomFilter.contains(QUESTION_PREFIX + params.getQuestionId())) {
                return false;
            }
            if (params.getAuthorId() != null && !bloomFilter.contains(AUTHOR_PREFIX + params.getAuthorId())) {
                return false;
            }
            if (params.getCollectionId() != null && !bloomFilter.contains(COLLECTION_PREFIX + params.getCollectionId())) {
                return false;
            }
            return true;
        } catch (Exception e) {
            log.warn("笔记查询布隆过滤器判断失败，将降级为直接查询数据库", e);
            return true;
        }
    }

    public void addNote(Note note) {
        if (note == null) {
            return;
        }
        try {
            RBloomFilter<String> bloomFilter = bloomFilter();
            if (note.getNoteId() != null) {
                bloomFilter.add(NOTE_PREFIX + note.getNoteId());
            }
            if (note.getQuestionId() != null) {
                bloomFilter.add(QUESTION_PREFIX + note.getQuestionId());
            }
            if (note.getAuthorId() != null) {
                bloomFilter.add(AUTHOR_PREFIX + note.getAuthorId());
            }
        } catch (Exception e) {
            log.warn("笔记布隆过滤器增量写入失败, noteId={}", note.getNoteId(), e);
        }
    }

    public void addCollection(Long collectionId) {
        if (collectionId == null) {
            return;
        }
        try {
            bloomFilter().add(COLLECTION_PREFIX + collectionId);
        } catch (Exception e) {
            log.warn("收藏夹布隆过滤器增量写入失败, collectionId={}", collectionId, e);
        }
    }

    private void initNoteRelatedKeys(RBloomFilter<String> bloomFilter) {
        List<Note> notes = noteMapper.selectList(Wrappers.lambdaQuery(Note.class)
                .select(Note::getNoteId, Note::getQuestionId, Note::getAuthorId));
        for (Note note : notes) {
            if (note.getNoteId() != null) {
                bloomFilter.add(NOTE_PREFIX + note.getNoteId());
            }
            if (note.getQuestionId() != null) {
                bloomFilter.add(QUESTION_PREFIX + note.getQuestionId());
            }
            if (note.getAuthorId() != null) {
                bloomFilter.add(AUTHOR_PREFIX + note.getAuthorId());
            }
        }
    }

    private void initCollectionKeys(RBloomFilter<String> bloomFilter) {
        List<Collection> collections = collectionMapper.selectList(Wrappers.lambdaQuery(Collection.class)
                .select(Collection::getCollectionId));
        for (Collection collection : collections) {
            if (collection.getCollectionId() != null) {
                bloomFilter.add(COLLECTION_PREFIX + collection.getCollectionId());
            }
        }
    }

    private RBloomFilter<String> bloomFilter() {
        return redissonClient.getBloomFilter(FILTER_NAME);
    }
}
