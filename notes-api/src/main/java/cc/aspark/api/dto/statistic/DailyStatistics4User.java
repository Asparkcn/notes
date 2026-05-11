package cc.aspark.api.dto.statistic;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyStatistics4User {
    private long todayLoginCount;
    private long todayRegisterCount;
    private long totalRegisterCount;
}
