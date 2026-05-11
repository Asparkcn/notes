package cc.aspark.common.interceptors;

import cc.aspark.common.context.UserContext;
import cc.aspark.common.model.dto.UserInfoDTO;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;


@Slf4j
@Component
@ConditionalOnClass(HandlerInterceptor.class)
public class UserHandlerInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String userInfo = request.getHeader("user-info");
        log.info("user-info:{}", userInfo);
        if (StrUtil.isNotBlank(userInfo)) {
            UserInfoDTO userInfoDTO = JSONUtil.toBean(userInfo, UserInfoDTO.class);
            UserContext.set(userInfoDTO);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        HandlerInterceptor.super.afterCompletion(request, response, handler, ex);
        UserContext.remove();
    }
}
