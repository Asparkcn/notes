package cc.aspark.api.client;

import cc.aspark.api.dto.statistic.DailyStatistics4Note;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(value = "content-service", path = "/notes")
public interface NoteClient {

    @PostMapping("/collect/{noteId}")
     ApiResponse<EmptyVO> collectNote(@PathVariable Long noteId);

    @DeleteMapping("/collect/{noteId}")
    ApiResponse<EmptyVO> unCollectNote(@PathVariable Long noteId);

    @GetMapping("/statistics")
    ApiResponse<DailyStatistics4Note> getNoteStatistics();
}
