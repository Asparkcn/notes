package cc.aspark.notificationservice.service;

import cc.aspark.common.model.base.ApiResponse;

import javax.mail.MessagingException;
import java.util.Map;

public interface EmailService {
    /**
     * 发送验证码邮件
     *
     * @param email 目标邮箱
     * @param type 验证码类型
     * @return 发送的code
     * @throws RuntimeException 如果发送邮件失败，将抛出异常
     */
    ApiResponse<String> sendVerificationCode(String email, String type);

    void sendVerificationCodeByTemplate(String to, String subject, String templateName, Map<String, Object> variables)
            throws MessagingException;
}
