package cc.aspark.analyticsservice.statistic;

import cc.aspark.analyticsservice.mapper.StatisticMapper;
import cc.aspark.analyticsservice.model.entity.Statistic;
import cc.aspark.api.client.NoteClient;
import cc.aspark.api.client.UserClient;
import cc.aspark.api.dto.statistic.DailyStatistics4Note;
import cc.aspark.api.dto.statistic.DailyStatistics4User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Slf4j
@Component
@RequiredArgsConstructor
public class DailyStatistics {

    private final StatisticMapper statisticMapper;
    private final UserClient userClient;
    private final NoteClient noteClient;

    /**
     * 统计日常提交笔记、登录数据
     */
    @Scheduled(cron = "0 59 23 * * ?")
    public void dailyStatistics() {

        Statistic statistic = new Statistic();

        // 获取统计数据
        // 用户
        DailyStatistics4User dailyStatistics4User = userClient.getUserStatistics().getData();
        // 笔记
        DailyStatistics4Note dailyStatistics4Note = noteClient.getNoteStatistics().getData();

        BeanUtils.copyProperties(statistic, dailyStatistics4User);
        BeanUtils.copyProperties(dailyStatistics4Note, dailyStatistics4Note);

        statistic.setDate(LocalDate.now());

        try {
            statisticMapper.insert(statistic);
            log.info("[定时任务]统计每日数据, 插入数据成功, statistic={}", statistic);
        } catch (Exception e) {
            log.error("[定时任务]统计每日数据, 插入数据失败, statistic={}, 错误详情={}", statistic, e.getMessage());
        }
    }
}
