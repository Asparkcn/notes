package cc.aspark.gatewayservice.filters;


import cc.aspark.common.model.dto.UserInfoDTO;
import cc.aspark.gatewayservice.properties.AuthProperties;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private final AuthProperties authProperties;
    private final AntPathMatcher antPathMatcher = new AntPathMatcher();
    private final static String USER_SERVICE_LOGIN_KEY = "user_service:login:";
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

//        if (isExclude(request.getPath().toString())) {
//            return chain.filter(exchange);
//        }

        String token = null;
        List<String> list = request.getHeaders().get("Authorization");
        if (list != null && !list.isEmpty()) {
            token = list.get(0);
        }

        String tokenKey = USER_SERVICE_LOGIN_KEY + token;
        String userId = stringRedisTemplate.opsForValue().get(tokenKey);
//        if (StrUtil.isEmpty(userId)) {
//            ServerHttpResponse response = exchange.getResponse();
//            response.setStatusCode(HttpStatus.OK);
//            response.getHeaders().add("Content-Type", MediaType.APPLICATION_JSON_VALUE);
//            DataBufferFactory bufferFactory  = response.bufferFactory();
//            ApiResponse<EmptyVO> body = ApiResponseUtil.error("用户未登录");
//            DataBuffer buffer = bufferFactory.wrap(JSONUtil.toJsonStr(body).getBytes(StandardCharsets.UTF_8));
//            return response.writeWith(Mono.just(buffer));
//        }

        UserInfoDTO userInfoDTO = new UserInfoDTO();
        if (StrUtil.isEmpty(userId)) {
            userInfoDTO.setLogin(false);
        } else {
            userInfoDTO.setUserId(Long.parseLong(userId));
            userInfoDTO.setToken(token);
            userInfoDTO.setLogin(true);
        }

        ServerWebExchange serverWebExchange = exchange.mutate()
                .request(builder -> builder.header("user-info", JSONUtil.toJsonStr(userInfoDTO)))
                .build();

        return chain.filter(serverWebExchange);
    }

    // TODO 186 9755 5778

    private boolean isExclude(String path) {
        return authProperties.getExcludePaths()
                .stream()
                .anyMatch(pathPattern -> antPathMatcher.match(pathPattern, path));
    }

    private boolean isInclude(String path) {
        return authProperties.getIncludePaths()
                .stream()
                .anyMatch(pathPattern -> antPathMatcher.match(pathPattern, path));
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
