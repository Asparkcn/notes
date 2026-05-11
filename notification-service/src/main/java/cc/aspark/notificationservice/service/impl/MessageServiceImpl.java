package cc.aspark.notificationservice.service.impl;

import cc.aspark.api.client.UserClient;
import cc.aspark.api.dto.user.SimpleUserDTO;
import cc.aspark.common.context.UserContext;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.notificationservice.mapper.MessageMapper;
import cc.aspark.notificationservice.model.dto.MessageDTO;
import cc.aspark.notificationservice.model.entity.Message;
import cc.aspark.notificationservice.model.enums.message.MessageType;
import cc.aspark.notificationservice.model.vo.MessageVO;
import cc.aspark.notificationservice.service.MessageService;
import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 消息服务实现类
 */
@Service
@RequiredArgsConstructor
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message>
        implements MessageService {

    private final MessageMapper messageMapper;
    private final UserClient userClient;

    @Override
    public int createMessage(MessageDTO messageDTO) {
        try {
            Message message = BeanUtil.copyProperties(messageDTO, Message.class);
            message.setCreatedAt(LocalDateTime.now());
            message.setUpdatedAt(LocalDateTime.now());

            if (messageDTO.getContent() == null) {
                message.setContent("");
            }

            return messageMapper.insert(message);
        } catch (Exception e) {
            throw new RuntimeException("创建消息通知失败: " + e.getMessage());
        }
    }

    @Override
    public ApiResponse<List<MessageVO>> getMessages() {

        Long currentUserId = UserContext.get().getUserId();

        // 获取用户所有的消息对象
        List<Message> messages = lambdaQuery().eq(Message::getReceiverId, currentUserId).list();

        List<Long> senderIds = messages.stream().map(Message::getSenderId).toList();

        // 将 message 专成 messageVO
        Map<Long, SimpleUserDTO> userMap = userClient.getUserMapByIds(senderIds).getData();

        List<MessageVO> messageVOS = messages.stream().map(message -> {
            MessageVO messageVO = new MessageVO();
            BeanUtils.copyProperties(message, messageVO);

            // 设置发送者信息
            MessageVO.Sender sender = new MessageVO.Sender();
            sender.setUserId(message.getSenderId());
            sender.setUsername(userMap.get(message.getSenderId()).getUsername());
            sender.setAvatarUrl(userMap.get(message.getSenderId()).getAvatarUrl());
            messageVO.setSender(sender);

            // 设置 target 信息
            if (!Objects.equals(message.getType(), MessageType.SYSTEM)) {
                MessageVO.Target target = new MessageVO.Target();
                target.setTargetId(message.getTargetId());
                target.setTargetType(message.getTargetType());
                // TODO: 获取评论/点赞 对应的 note 的 question 信息

            }

            return messageVO;
        }).toList();

        return ApiResponse.success(messageVOS);
    }

    @Override
    public ApiResponse<EmptyVO> markAsRead(Long messageId) {
        Long currentUserId = UserContext.get().getUserId();
        messageMapper.markAsRead(messageId, currentUserId);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<EmptyVO> markAsReadBatch(List<Long> messageIds) {
        Long currentUserId = UserContext.get().getUserId();
        messageMapper.markAsReadBatch(messageIds, currentUserId);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<EmptyVO> markAllAsRead() {
        Long currentUserId = UserContext.get().getUserId();
        messageMapper.markAllAsRead(currentUserId);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<EmptyVO> deleteMessage(Long messageId) {
        Long currentUserId = UserContext.get().getUserId();
        messageMapper.deleteMessage(messageId, currentUserId);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<Integer> getUnreadCount() {
        Long currentUserId = UserContext.get().getUserId();
        Integer count = messageMapper.countUnread(currentUserId);

        return ApiResponse.success(count);
    }
}
