package cc.aspark.common.model.dto;

import lombok.Data;

@Data
public class UserInfoDTO {
    private Long userId;
    private String token;
    private boolean isLogin;
}
