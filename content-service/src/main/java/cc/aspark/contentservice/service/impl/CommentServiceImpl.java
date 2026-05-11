package cc.aspark.contentservice.service.impl;

import cc.aspark.api.client.UserClient;
import cc.aspark.api.dto.user.SimpleUserDTO;
import cc.aspark.common.context.UserContext;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.common.model.base.Pagination;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.common.utils.PaginationUtils;
import cc.aspark.contentservice.mapper.CommentLikeMapper;
import cc.aspark.contentservice.mapper.CommentMapper;
import cc.aspark.contentservice.model.dto.comment.CommentQueryParams;
import cc.aspark.contentservice.model.dto.comment.CreateCommentRequest;
import cc.aspark.contentservice.model.dto.comment.UpdateCommentRequest;
import cc.aspark.contentservice.model.dto.message.MessageDTO;
import cc.aspark.contentservice.model.entity.Comment;
import cc.aspark.contentservice.model.entity.CommentLike;
import cc.aspark.contentservice.model.entity.Note;
import cc.aspark.contentservice.model.enums.message.MessageTargetType;
import cc.aspark.contentservice.model.enums.message.MessageType;
import cc.aspark.contentservice.model.vo.comment.CommentVO;
import cc.aspark.contentservice.model.vo.user.UserActionVO;
import cc.aspark.contentservice.service.CommentLikeService;
import cc.aspark.contentservice.service.CommentService;
import cc.aspark.contentservice.service.NoteService;
import cn.hutool.core.bean.BeanUtil;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 评论服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment>
        implements CommentService {

    private final CommentMapper commentMapper;
    private final NoteService noteService;
    private final UserClient userClient;
    private final CommentLikeService commentLikeService;
    private final CommentLikeMapper commentLikeMapper;
    private final RabbitTemplate rabbitTemplate;

    @Override
    @Transactional
    @SentinelResource(value = "create_comment", blockHandler = "createCommentBlocked", fallback = "createCommentFallback")
    public ApiResponse<Long> createComment(CreateCommentRequest request) {
        try {
            Long userId = UserContext.get().getUserId();

            // 获取笔记信息
            Note note = noteService.getById(request.getNoteId());
            if (note == null) {
                return ApiResponse.error(HttpStatus.NOT_FOUND.value(), "笔记不存在");
            }

            // 创建评论
            Comment comment = new Comment();
            comment.setNoteId(request.getNoteId());
            comment.setContent(request.getContent());
            comment.setAuthorId(userId);
            comment.setParentId(request.getParentId());
            comment.setLikeCount(0);
            comment.setReplyCount(0);
            comment.setCreatedAt(LocalDateTime.now());
            comment.setUpdatedAt(LocalDateTime.now());

            commentMapper.insert(comment);

            // 增加笔记评论数
            noteService.lambdaUpdate()
                    .eq(Note::getNoteId, request.getNoteId())
                    .setSql("comment_count = comment_count + 1")
                    .update();

            // 如果是回复评论，增加父评论的回复数
            if (request.getParentId() != 0) {
                lambdaUpdate()
                        .eq(Comment::getParentId, request.getParentId())
                        .setSql("reply_count = reply_count + 1")
                        .update();
            }

            // 发送评论通知
            MessageDTO messageDTO = new MessageDTO();

            messageDTO.setType(MessageType.COMMENT);
            messageDTO.setTargetType(MessageTargetType.NOTE);
            messageDTO.setTargetId(request.getNoteId());
            messageDTO.setReceiverId(note.getAuthorId());
            messageDTO.setSenderId(userId);
            messageDTO.setContent(request.getContent());
            messageDTO.setIsRead(false);

            rabbitTemplate.convertAndSend("message.direct", "message", messageDTO);

            return ApiResponse.success(comment.getCommentId());
        } catch (Exception e) {
            log.error("创建评论失败", e);
            throw new RuntimeException("创建评论失败");
        }
    }

    public ApiResponse<Long> createCommentBlocked(CreateCommentRequest request, BlockException exception) {
        return ApiResponse.error(429, "评论提交过于频繁，请稍后再试");
    }

    public ApiResponse<Long> createCommentFallback(CreateCommentRequest request, Throwable throwable) {
        log.warn("评论服务降级，noteId={}", request.getNoteId(), throwable);
        return ApiResponse.error(503, "评论服务暂时不可用，请稍后重试");
    }

    @Override
    @Transactional
    public ApiResponse<EmptyVO> updateComment(Long commentId, UpdateCommentRequest request) {
        Long userId = UserContext.get().getUserId();

        // 查询评论
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return ApiResponse.error(HttpStatus.NOT_FOUND.value(), "评论不存在");
        }

        // 检查权限
        if (!comment.getAuthorId().equals(userId)) {
            return ApiResponse.error(HttpStatus.FORBIDDEN.value(), "无权修改该评论");
        }

        try {
            // 更新评论
            comment.setContent(request.getContent());
            comment.setUpdatedAt(LocalDateTime.now());
            commentMapper.updateById(comment);
            return ApiResponse.success(new EmptyVO());
        } catch (Exception e) {
            log.error("更新评论失败", e);
            throw new RuntimeException("更新评论失败");
        }
    }

    @Override
    @Transactional
    public ApiResponse<EmptyVO> deleteComment(Long commentId) {
        Long userId = UserContext.get().getUserId();

        // 查询评论
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return ApiResponse.error(HttpStatus.NOT_FOUND.value(), "评论不存在");
        }

        // 检查权限
        if (!comment.getAuthorId().equals(userId)) {
            return ApiResponse.error(HttpStatus.FORBIDDEN.value(), "无权删除该评论");
        }

        try {
            // 删除评论
            commentMapper.deleteById(commentId);
            // TODO 需要改造传参
//            // 减少笔记评论数
//            noteService.lambdaUpdate()
//                    .eq(Note::getNoteId, request.getNoteId())
//                    .setSql("comment_count = comment_count - 1")
//                    .update();
//
//            // 如果是回复评论，减少父评论的回复数
//            if (request.getParentId() != null) {
//                lambdaUpdate()
//                        .eq(Comment::getParentId, request.getParentId())
//                        .setSql("reply_count = reply_count - 1")
//                        .update();
//            }
            return ApiResponse.success(new EmptyVO());
        } catch (Exception e) {
            log.error("删除评论失败", e);
            throw new RuntimeException("删除评论失败");
        }
    }

    @Override
    public ApiResponse<List<CommentVO>> getComments(CommentQueryParams params) {
        try {
            // 拉取整棵评论树（一个 note 通常也就几百条，足够了）
            List<Comment> comments = lambdaQuery().eq(Comment::getNoteId, params.getNoteId()).list();

            if (CollectionUtils.isEmpty(comments)) {
                return ApiResponse.success(Collections.emptyList());
            }

            /* ---------- 数据准备：分组 + 批量查询 ---------- */

            // 2.1 一级评论列表
            List<Comment> firstLevel = comments.stream()
                    .filter(comment -> comment.getParentId() == null || comment.getParentId() == 0)
                    .sorted(Comparator.comparing(Comment::getCreatedAt))      // 按时间升序
                    .toList();

            int from = PaginationUtils.calculateOffset(params.getPage(), params.getPageSize());
            if (from >= firstLevel.size()) {
                return ApiResponse.success(Collections.emptyList());          // 页码溢出，直接返回空
            }

            int to = Math.min(from + params.getPageSize(), firstLevel.size());
            List<Comment> pagedFirst = firstLevel.subList(from, to);

            // 2.3 parentId  => children
            Map<Long, List<Comment>> repliesMap = comments.stream()
                    .filter(comment -> comment.getParentId() != null)
                    .collect(Collectors.groupingBy(Comment::getParentId));

            // 2.4 批量获取作者信息
            List<Long> authorIds = comments.stream()
                    .map(Comment::getAuthorId)
                    .collect(Collectors.toList());

            Map<Long, SimpleUserDTO> authorMap = userClient.getUserMapByIds(authorIds).getData();

            // 2.5 当前用户一次性查点赞
            Long currentUserId = UserContext.get().getUserId();

            Set<Long> likedSet;
            if (currentUserId != null) {
                List<Long> allCommentIds = comments.stream()
                        .map(Comment::getCommentId)
                        .toList();
                likedSet = new HashSet<>(commentLikeMapper.findUserLikedCommentIds(currentUserId, allCommentIds));
            } else {
                likedSet = Collections.emptySet();
            }

            /* ---------- 递归装配 VO ---------- */
            List<CommentVO> result = pagedFirst.stream()
                    .map(c -> toVO(c, repliesMap, authorMap, likedSet))
                    .toList();

            Pagination pagination = new Pagination(params.getPage(), params.getPageSize(), firstLevel.size());

            return ApiResponseUtil.success("", result, pagination);
        } catch (Exception e) {
            log.error("获取评论列表失败", e);
            return ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR.value(), "获取评论列表失败");
        }
    }

    /**
     * 把 Comment 递归转换成 CommentVO
     */
    private CommentVO toVO(Comment comment,
                           Map<Long, List<Comment>> repliesMap,
                           Map<Long, SimpleUserDTO> authorMap,
                           Set<Long> likedSet) {
        CommentVO commentVO = BeanUtil.copyProperties(comment, CommentVO.class);

        // 作者信息
        SimpleUserDTO author = authorMap.get(comment.getAuthorId());
        if (author != null) {
            CommentVO.SimpleAuthorVO simpleAuthorVO = BeanUtil.copyProperties(author, CommentVO.SimpleAuthorVO.class);
            commentVO.setAuthor(simpleAuthorVO);
        }

        // 当前用户动作
        if (!likedSet.isEmpty()) {
            UserActionVO actions = new UserActionVO();
            actions.setIsLiked(likedSet.contains(comment.getCommentId()));
            commentVO.setUserActions(actions);
        } else {
            commentVO.setUserActions(new UserActionVO());
            commentVO.getUserActions().setIsLiked(false);
        }

        // 递归子评论
        List<Comment> children = repliesMap.get(comment.getCommentId());
        if (children != null && !children.isEmpty()) {
            List<CommentVO> childVOs = children.stream()
                    .map(child -> toVO(child, repliesMap, authorMap, likedSet))
                    .toList();
            commentVO.setReplies(childVOs);
        } else {
            commentVO.setReplies(Collections.emptyList());
        }
        return commentVO;
    }

    @Override
    @Transactional
    public ApiResponse<EmptyVO> likeComment(Long commentId) {
        Long userId = UserContext.get().getUserId();

        // 查询评论
        Comment comment = commentMapper.selectById(commentId);

        if (comment == null) {
            return ApiResponse.error(HttpStatus.NOT_FOUND.value(), "评论不存在");
        }

        try {
            // 增加评论点赞数
            lambdaUpdate()
                    .eq(Comment::getCommentId, commentId)
                    .setSql("like_count = like_count + 1");
            CommentLike commentLike = new CommentLike();

            commentLike.setCommentId(commentId);
            commentLike.setUserId(userId);

            commentLikeMapper.insert(commentLike);

            // TODO 消息推送
//            MessageDTO messageDTO = new MessageDTO();
//
//            messageDTO.setType(MessageType.LIKE);
//            messageDTO.setReceiverId(comment.getAuthorId());
//            messageDTO.setSenderId(userId);
//            messageDTO.setTargetType(MessageTargetType.NOTE);
//            messageDTO.setTargetId(comment.getNoteId());
//            messageDTO.setIsRead(false);
//
//            messageService.createMessage(messageDTO);
            return ApiResponse.success(new EmptyVO());
        } catch (Exception e) {
            log.error("点赞评论失败", e);
            throw new RuntimeException("点赞评论失败");
        }
    }

    @Override
    @Transactional
    public ApiResponse<EmptyVO> unlikeComment(Long commentId) {
        Long userId = UserContext.get().getUserId();

        // 查询评论
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return ApiResponse.error(HttpStatus.NOT_FOUND.value(), "评论不存在");
        }

        try {
            // 减少评论点赞数
            lambdaUpdate()
                    .eq(Comment::getCommentId, commentId)
                    .ge(Comment::getLikeCount, 0)
                    .setSql("like_count = like_count - 1")
                    .update();
            commentLikeService.lambdaUpdate()
                    .eq(CommentLike::getCommentId, commentId)
                    .eq(CommentLike::getUserId, userId)
                    .remove();
            return ApiResponse.success(new EmptyVO());
        } catch (Exception e) {
            log.error("取消点赞评论失败", e);
            throw new RuntimeException("取消点赞评论失败");
        }
    }
}
