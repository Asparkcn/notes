package cc.aspark.searchservice.service;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.searchservice.model.dto.NoteIndexRequest;
import cc.aspark.searchservice.model.dto.SearchRequest;
import cc.aspark.searchservice.model.vo.NoteSearchVO;

import java.util.List;

public interface SearchService {

    ApiResponse<List<NoteSearchVO>> searchNotes(SearchRequest request);

    ApiResponse<EmptyVO> saveOrUpdateNote(NoteIndexRequest request);

    ApiResponse<EmptyVO> deleteNote(Long noteId);
}
