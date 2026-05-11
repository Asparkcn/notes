package cc.aspark.contentservice.controller.user;

import cc.aspark.common.anno.NeedLogin;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.contentservice.model.dto.comment.CommentQueryParams;
import cc.aspark.contentservice.model.dto.comment.CreateCommentRequest;
import cc.aspark.contentservice.model.dto.comment.UpdateCommentRequest;
import cc.aspark.contentservice.model.vo.comment.CommentVO;
import cc.aspark.contentservice.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 评论控制器
 */
@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    /**
     * 获取评论列表
     *
     * @param params 查询参数
     * @return 评论列表
     */
    @GetMapping
    public ApiResponse<List<CommentVO>> getComments(
            @Valid CommentQueryParams params) {
        return commentService.getComments(params);
    }

    /**
     * 创建评论
     *
     * @param request 创建评论请求
     * @return 创建的评论ID
     */
    @NeedLogin
    @PostMapping
    public ApiResponse<Long> createComment(
            @Valid
            @RequestBody
            CreateCommentRequest request) {
        return commentService.createComment(request);
    }

    /**
     * 更新评论
     *
     * @param commentId 评论ID
     * @param request   更新评论请求
     * @return 空响应
     */
    @NeedLogin
    @PatchMapping("/{commentId}")
    public ApiResponse<EmptyVO> updateComment(
            @PathVariable("commentId") Long commentId,
            @Valid
            @RequestBody
            UpdateCommentRequest request) {
        return commentService.updateComment(commentId, request);
    }

    /**
     * 删除评论
     *
     * @param commentId 评论ID
     * @return 空响应
     */
    @NeedLogin
    @DeleteMapping("/{commentId}")
    public ApiResponse<EmptyVO> deleteComment(
            @PathVariable("commentId") Long commentId) {
        return commentService.deleteComment(commentId);
    }

    /**
     * 点赞评论
     *
     * @param commentId 评论ID
     * @return 空响应
     */
    @NeedLogin
    @PostMapping("/{commentId}/like")
    public ApiResponse<EmptyVO> likeComment(
            @PathVariable("commentId") Long commentId) {
        return commentService.likeComment(commentId);
    }

    /**
     * 取消点赞评论
     *
     * @param commentId 评论ID
     * @return 空响应
     */
    @NeedLogin
    @DeleteMapping("/{commentId}/like")
    public ApiResponse<EmptyVO> unlikeComment(
            @PathVariable("commentId") Long commentId) {
        return commentService.unlikeComment(commentId);
    }
}