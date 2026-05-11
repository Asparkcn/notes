package cc.aspark.analyticsservice.service.impl;

import cc.aspark.analyticsservice.mapper.StatisticMapper;
import cc.aspark.analyticsservice.model.dto.StatisticQueryParam;
import cc.aspark.analyticsservice.model.entity.Statistic;
import cc.aspark.analyticsservice.service.StatisticService;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.Pagination;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.common.utils.PaginationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StatisticServiceImpl implements StatisticService {

    private final StatisticMapper statisticMapper;

    @Override
    public ApiResponse<List<Statistic>> getStatistic(StatisticQueryParam queryParam) {

        Integer page = queryParam.getPage();
        Integer pageSize = queryParam.getPageSize();
        int offset = PaginationUtils.calculateOffset(page, pageSize);
        int total = statisticMapper.countStatistic();

        Pagination pagination = new Pagination(page, pageSize, total);

        try {
            List<Statistic> statistics = statisticMapper.findByPage(pageSize, offset);
            return ApiResponseUtil.success("获取统计列表成功", statistics, pagination);
        } catch (Exception e) {
            return ApiResponseUtil.error(e.getMessage());
        }
    }
}
