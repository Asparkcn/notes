package cc.aspark.searchservice.controller;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.searchservice.model.dto.NoteIndexRequest;
import cc.aspark.searchservice.model.dto.SearchRequest;
import cc.aspark.searchservice.model.vo.NoteSearchVO;
import cc.aspark.searchservice.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Min;
import java.util.List;

@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping("/notes")
    public ApiResponse<List<NoteSearchVO>> searchNotes(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(defaultValue = "20") @Min(1) Integer pageSize) {
        SearchRequest request = new SearchRequest();
        request.setKeyword(keyword);
        request.setPage(page);
        request.setPageSize(pageSize);
        return searchService.searchNotes(request);
    }

    @PostMapping("/admin/notes")
    public ApiResponse<EmptyVO> saveOrUpdateNote(@Valid @RequestBody NoteIndexRequest request) {
        return searchService.saveOrUpdateNote(request);
    }

    @DeleteMapping("/admin/notes/{noteId}")
    public ApiResponse<EmptyVO> deleteNote(@PathVariable Long noteId) {
        return searchService.deleteNote(noteId);
    }
} 
