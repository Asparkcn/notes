package cc.aspark.searchservice.service.impl;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.common.model.base.Pagination;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.searchservice.model.document.NoteDocument;
import cc.aspark.searchservice.model.dto.NoteIndexRequest;
import cc.aspark.searchservice.model.dto.SearchRequest;
import cc.aspark.searchservice.model.vo.NoteSearchVO;
import cc.aspark.searchservice.repository.NoteSearchRepository;
import cc.aspark.searchservice.service.SearchService;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.elasticsearch.index.query.QueryBuilders.multiMatchQuery;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private final ElasticsearchOperations elasticsearchOperations;
    private final NoteSearchRepository noteSearchRepository;

    @Override
    @SentinelResource(value = "search_notes", blockHandler = "searchNotesBlocked", fallback = "searchNotesFallback")
    public ApiResponse<List<NoteSearchVO>> searchNotes(SearchRequest request) {
        String keyword = request.getKeyword().trim();
        int page = request.getPage() - 1;
        int pageSize = request.getPageSize();

        NativeSearchQuery query = new NativeSearchQueryBuilder()
                .withQuery(multiMatchQuery(keyword, "questionTitle", "content"))
                .withPageable(PageRequest.of(page, pageSize))
                .build();

        SearchHits<NoteDocument> searchHits = elasticsearchOperations.search(query, NoteDocument.class);
        List<NoteSearchVO> records = searchHits.getSearchHits()
                .stream()
                .map(SearchHit::getContent)
                .map(this::toVO)
                .collect(Collectors.toList());

        Pagination pagination = new Pagination(request.getPage(), request.getPageSize(), searchHits.getTotalHits());
        return ApiResponseUtil.success("搜索成功", records, pagination);
    }

    @Override
    public ApiResponse<EmptyVO> saveOrUpdateNote(NoteIndexRequest request) {
        NoteDocument document = new NoteDocument();
        BeanUtils.copyProperties(request, document);
        document.setId(String.valueOf(request.getNoteId()));
        if (document.getCreatedAt() == null) {
            document.setCreatedAt(LocalDateTime.now());
        }
        if (document.getUpdatedAt() == null) {
            document.setUpdatedAt(LocalDateTime.now());
        }
        if (!StringUtils.hasText(document.getQuestionTitle())) {
            document.setQuestionTitle("");
        }
        noteSearchRepository.save(document);
        return ApiResponseUtil.success("索引更新成功");
    }

    @Override
    public ApiResponse<EmptyVO> deleteNote(Long noteId) {
        noteSearchRepository.deleteById(String.valueOf(noteId));
        return ApiResponseUtil.success("索引删除成功");
    }

    public ApiResponse<List<NoteSearchVO>> searchNotesBlocked(SearchRequest request, BlockException exception) {
        return ApiResponse.error(429, "当前搜索人数较多，请稍后再试", Collections.emptyList());
    }

    public ApiResponse<List<NoteSearchVO>> searchNotesFallback(SearchRequest request, Throwable throwable) {
        log.warn("搜索服务降级，keyword={}", request.getKeyword(), throwable);
        return ApiResponse.error(503, "搜索服务暂时不可用，请稍后重试", Collections.emptyList());
    }

    private NoteSearchVO toVO(NoteDocument document) {
        NoteSearchVO vo = new NoteSearchVO();
        BeanUtils.copyProperties(document, vo);
        return vo;
    }
}
