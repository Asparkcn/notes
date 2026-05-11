package cc.aspark.notificationservice.listener;

import cc.aspark.notificationservice.model.dto.MessageDTO;
import cc.aspark.notificationservice.model.entity.Message;
import cc.aspark.notificationservice.service.MessageService;
import cn.hutool.core.bean.BeanUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageTaskListener {

    private final MessageService messageService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "message.queue"),
            exchange = @Exchange(name = "message.direct"),
            key = "message"
    ))
    @Transactional(rollbackFor = Exception.class)
    public void handleMessageTask(MessageDTO messageDTO) {
        log.info("Received message: {}", messageDTO);
        // 1. 先把消息存入数据库
        Message message = BeanUtil.copyProperties(messageDTO, Message.class);
        message.setCreatedAt(LocalDateTime.now());
        message.setUpdatedAt(LocalDateTime.now());
        boolean saved = messageService.save(message);
        log.info("Saved Message: {}", saved);

        // 2. 如果用户在线，尝试推送消息

    }
}
