package cc.aspark.api.client;

import cc.aspark.api.dto.statistic.DailyStatistics4User;
import cc.aspark.api.dto.user.SimpleUserDTO;
import cc.aspark.api.fallback.UserClientFallback;
import cc.aspark.common.model.base.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@FeignClient(value = "user-service", path = "/users", fallback = UserClientFallback.class)
public interface UserClient {
    @GetMapping
    ApiResponse<Map<Long, SimpleUserDTO>> getUserMapByIds(@RequestParam List<Long> userIds);

    @GetMapping("/statistics")
    ApiResponse<DailyStatistics4User> getUserStatistics();
}
