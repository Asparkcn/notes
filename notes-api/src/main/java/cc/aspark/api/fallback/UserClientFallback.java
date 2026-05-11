package cc.aspark.api.fallback;

import cc.aspark.api.client.UserClient;
import cc.aspark.api.dto.statistic.DailyStatistics4User;
import cc.aspark.api.dto.user.SimpleUserDTO;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.utils.ApiResponseUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Slf4j
public class UserClientFallback implements FallbackFactory<UserClient> {
    @Override
    public UserClient create(Throwable cause) {
        return new UserClient() {
            @Override
            public ApiResponse<Map<Long, SimpleUserDTO>> getUserMapByIds(List<Long> userIds) {
                log.error("UserClientFallback.getUserMapByIds: userIds={}", userIds);
                return ApiResponseUtil.success("获取用户信息成功", Collections.emptyMap());
            }

            @Override
            public ApiResponse<DailyStatistics4User> getUserStatistics() {
                log.error("UserClientFallback.getUserStatistics");
                return ApiResponseUtil.success("success", new DailyStatistics4User());
            }
        };
    }
}
