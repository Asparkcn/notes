package cc.aspark.notificationservice.service.impl;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.common.utils.RandomCodeUtil;
import cc.aspark.notificationservice.service.EmailService;
import cc.aspark.notificationservice.task.EmailTask;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final StringRedisTemplate stringRedisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final static String USER_SERVICE_VCODE_KEY = "user_service:vcode:";

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${mail.verify-code.limit-expire-seconds:300}")
    private int limitExpireSeconds;

    @Override
    @SentinelResource(value = "send_verify_code", blockHandler = "sendVerificationCodeBlocked", fallback = "sendVerificationCodeFallback")
    public ApiResponse<String> sendVerificationCode(String email, String type) {
        // 检查发送频率
        int waitingTime = checkRateLimited(email);
        if (waitingTime >= 0) {
            return ApiResponseUtil.error(String.format("验证码发送太频繁，请%d秒后重试", waitingTime));
        }

        // 生成6位随机验证码
        String verificationCode = RandomCodeUtil.generateNumberCode(6);

        // 实现异步发送邮件的逻辑
        try {

            // 创建邮件任务
            EmailTask emailTask = new EmailTask();

            // 初始化邮件任务内容
            // 1. 邮件目的邮箱
            // 2. 验证码
            // 3. 时间戳
            emailTask.setEmail(email);
            emailTask.setCode(verificationCode);
            emailTask.setOperationType(EmailTask.OperationType.valueOf(type.toUpperCase(Locale.ROOT)));
            emailTask.setTimestamp(System.currentTimeMillis());

            // 将邮件任务存入消息队列
            rabbitTemplate.convertAndSend("email.direct", "vcode", emailTask);

            // 设置 email 发送注册验证码的限制
            return ApiResponseUtil.success("验证码发送成功");
        } catch (Exception e) {
            log.error("发送验证码邮件失败", e);
            return ApiResponseUtil.error("验证码发送验证码失败，请稍后重试");
        }
    }

    public ApiResponse<String> sendVerificationCodeBlocked(String email, String type, BlockException exception) {
        return ApiResponse.error(429, "验证码请求过于频繁，请稍后再试");
    }

    public ApiResponse<String> sendVerificationCodeFallback(String email, String type, Throwable throwable) {
        log.warn("验证码服务降级，email={}", email, throwable);
        return ApiResponse.error(503, "验证码服务暂时不可用，请稍后重试");
    }

    private int checkRateLimited(String email) {
        String key = USER_SERVICE_VCODE_KEY + email;
        String existVerificationCode = stringRedisTemplate.opsForValue().get(key);
        if (existVerificationCode == null) {
            return -1;
        }
        // 1. 获取验证码剩余有效期
        Long ttl = stringRedisTemplate.getExpire(key, TimeUnit.SECONDS);
        // 2. 计算从验证码发送开始，已经经过的时间
        long elapsedTime = limitExpireSeconds - ttl;
        // 3. 如果小于 60 秒，返回还需要等待的时间
        if (elapsedTime < 60) {
            return (int) (60 - elapsedTime);
        }
        return -1;
    }

    public void sendVerificationCodeByTemplate(String to, String subject, String templateName, Map<String, Object> variables)
            throws MessagingException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());

        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);

        Context context = new Context();
        if (variables != null) {
            variables.forEach(context::setVariable);
        }

        String content = templateEngine.process(templateName, context);
        helper.setText(content, true);

        mailSender.send(mimeMessage);
    }

}
