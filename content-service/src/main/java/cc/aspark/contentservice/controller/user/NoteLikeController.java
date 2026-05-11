package cc.aspark.contentservice.controller.user;

import cc.aspark.common.anno.NeedLogin;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.contentservice.service.NoteLikeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/like/note")
@RequiredArgsConstructor
public class NoteLikeController {

    private final NoteLikeService noteLikeService;

    @NeedLogin
    @PostMapping("/{noteId}")
    public ApiResponse<EmptyVO> likeNote(@PathVariable Long noteId) {
        return noteLikeService.likeNote(noteId);
    }

    @NeedLogin
    @DeleteMapping("/{noteId}")
    public ApiResponse<EmptyVO> unlikeNote(@PathVariable Long noteId) {
        return noteLikeService.unlikeNote(noteId);
    }
}
