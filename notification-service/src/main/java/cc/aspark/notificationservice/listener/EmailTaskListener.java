package cc.aspark.notificationservice.listener;

import cc.aspark.notificationservice.service.EmailService;
import cc.aspark.notificationservice.task.EmailTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailTaskListener {

    private final static String USER_VCODE_KEY = "user:vcode:";
    private final EmailService emailService;
    private final StringRedisTemplate stringRedisTemplate;

    @Value("${mail.verify-code.limit-expire-seconds:300}")
    private int limitExpireSeconds;

    @Value("${mail.verify-code.subject:云记 - 验证码}")
    private String verifyCodeEmailSubject;

    @Value("${mail.verify-code.template-name:verify-code}")
    private String verifyCodeEmailTemplateName;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "vcode.queue"),
            exchange = @Exchange(name = "email.direct"),
            key = "vcode"
    ))
    public void handleEmailTask(EmailTask emailTask) {
        try {
            String to = emailTask.getEmail();
            String verifyCode = emailTask.getCode();
            String operationType = emailTask.getOperationType().name;
            Map<String,Object> variables = new HashMap<>();
            variables.put("verifyCode", verifyCode);
            variables.put("operationType", operationType);
            emailService.sendVerificationCodeByTemplate(to, verifyCodeEmailSubject, verifyCodeEmailTemplateName, variables);
            String key = USER_VCODE_KEY + emailTask.getEmail();
            stringRedisTemplate.opsForValue().set(key, verifyCode, limitExpireSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

    }
}
