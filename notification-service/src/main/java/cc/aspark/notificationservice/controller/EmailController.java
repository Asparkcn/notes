package cc.aspark.notificationservice.controller;


import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.notificationservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;


@RestController
@RequestMapping("/email")
@RequiredArgsConstructor
@Validated
public class EmailController {

    private final EmailService emailService;

    @GetMapping("/verify-code")
    public ApiResponse<String> sendVerifyCode(@RequestParam @NotBlank @Email String email, String type) {
        return emailService.sendVerificationCode(email, type);
    }
}