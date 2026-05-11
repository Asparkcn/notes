package cc.aspark.analyticsservice.controller;

import cc.aspark.analyticsservice.model.dto.StatisticQueryParam;
import cc.aspark.analyticsservice.model.entity.Statistic;
import cc.aspark.analyticsservice.service.StatisticService;
import cc.aspark.common.model.base.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/statistic")
@RequiredArgsConstructor
public class StatisticController {

    private final StatisticService statisticService;

    @GetMapping("/statistic")
    public ApiResponse<List<Statistic>> getStatistic(@Valid StatisticQueryParam queryParam) {
        return statisticService.getStatistic(queryParam);
    }
}
