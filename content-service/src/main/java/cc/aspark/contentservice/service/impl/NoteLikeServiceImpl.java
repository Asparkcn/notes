package cc.aspark.contentservice.service.impl;

import cc.aspark.common.context.UserContext;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.contentservice.mapper.NoteLikeMapper;
import cc.aspark.contentservice.model.dto.message.MessageDTO;
import cc.aspark.contentservice.model.entity.Note;
import cc.aspark.contentservice.model.entity.NoteLike;
import cc.aspark.contentservice.model.enums.message.MessageTargetType;
import cc.aspark.contentservice.model.enums.message.MessageType;
import cc.aspark.contentservice.service.NoteLikeService;
import cc.aspark.contentservice.service.NoteService;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class NoteLikeServiceImpl extends ServiceImpl<NoteLikeMapper, NoteLike>
        implements NoteLikeService {

    private final NoteLikeMapper noteLikeMapper;
    private final NoteService noteService;
    private final RabbitTemplate rabbitTemplate;

    @Override
    @Transactional
    @SentinelResource(value = "like_note", blockHandler = "likeNoteBlocked", fallback = "likeNoteFallback")
    public ApiResponse<EmptyVO> likeNote(Long noteId) {
        Long userId = UserContext.get().getUserId();

        // 查询笔记
        Note note = noteService.getById(noteId);
        if (note == null) {
            return ApiResponseUtil.error("笔记不存在");
        }

        try {
            // 创建点赞记录
            NoteLike noteLike = new NoteLike();
            noteLike.setNoteId(noteId);
            noteLike.setUserId(userId);
            noteLike.setCreatedAt(LocalDateTime.now());
            noteLike.setUpdatedAt(LocalDateTime.now());
            noteLikeMapper.insert(noteLike);

            // 增加笔记点赞数
            boolean liked = noteService
                    .lambdaUpdate()
                    .eq(Note::getNoteId, noteId)
                    .setSql("like_count = like_count + 1")
                    .update();
            if (!liked) {
                throw new RuntimeException("点赞失败");
            }

            // 消息通知
            MessageDTO messageDTO = new MessageDTO();
            messageDTO.setType(MessageType.LIKE);
            messageDTO.setReceiverId(note.getAuthorId());
            messageDTO.setSenderId(userId);
            messageDTO.setTargetId(noteId);
            messageDTO.setTargetType(MessageTargetType.NOTE);
            messageDTO.setIsRead(false);

            rabbitTemplate.convertAndSend("message.direct", "message", messageDTO);

            return ApiResponseUtil.success("点赞成功");
        } catch (Exception e) {
            throw new RuntimeException("点赞失败");
        }
    }

    public ApiResponse<EmptyVO> likeNoteBlocked(Long noteId, BlockException exception) {
        return ApiResponse.error(429, "操作过于频繁，请稍后再试");
    }

    public ApiResponse<EmptyVO> likeNoteFallback(Long noteId, Throwable throwable) {
        log.warn("点赞服务降级，noteId={}", noteId, throwable);
        return ApiResponse.error(503, "点赞服务暂时不可用，请稍后重试");
    }

    @Override
    @Transactional
    public ApiResponse<EmptyVO> unlikeNote(Long noteId) {
        Long userId = UserContext.get().getUserId();

        // 查询笔记
        Note note = noteService.getById(noteId);
        if (note == null) {
            return ApiResponseUtil.error("笔记不存在");
        }

        try {
            // 删除点赞记录
            boolean deleted = lambdaUpdate()
                    .eq(NoteLike::getNoteId, noteId)
                    .eq(NoteLike::getUserId, userId)
                    .remove();

            if (deleted) {
                // 减少笔记点赞数
                boolean unliked = noteService
                        .lambdaUpdate()
                        .eq(Note::getNoteId, noteId)
                        .ge(Note::getLikeCount, 0)
                        .setSql("like_count = like_count - 1")
                        .update();
                if (!unliked) {
                    throw new RuntimeException("取消点赞失败");
                }
            }
            return ApiResponseUtil.success("取消点赞成功");
        } catch (Exception e) {
            throw new RuntimeException("取消点赞失败");
        }
    }

}
