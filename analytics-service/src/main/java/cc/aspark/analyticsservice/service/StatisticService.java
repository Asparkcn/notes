package cc.aspark.analyticsservice.service;

import cc.aspark.analyticsservice.model.dto.StatisticQueryParam;
import cc.aspark.analyticsservice.model.entity.Statistic;
import cc.aspark.common.model.base.ApiResponse;

import java.util.List;

public interface StatisticService {
    /**
     * 获取统计信息
     * @param queryParam 查询参数，用于指定统计条件
     * @return 返回一个ApiResponse对象，其中包含符合查询条件的统计信息列表
     */
    ApiResponse<List<Statistic>> getStatistic(StatisticQueryParam queryParam);
}
