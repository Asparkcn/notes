package cc.aspark.common.interceptors;

import cc.aspark.common.context.UserContext;
import cc.aspark.common.model.dto.UserInfoDTO;
import cn.hutool.json.JSONUtil;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnClass(RequestInterceptor.class)
public class UserRequestInterceptor implements RequestInterceptor {
    @Override
    public void apply(RequestTemplate requestTemplate) {
        UserInfoDTO userInfo = UserContext.get();
        if (userInfo != null) {
            requestTemplate.header("user-info", JSONUtil.toJsonStr(userInfo));
        }
    }
}
