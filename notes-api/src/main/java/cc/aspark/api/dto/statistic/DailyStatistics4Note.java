package cc.aspark.api.dto.statistic;

import lombok.Data;

@Data
public class DailyStatistics4Note {
    private Integer todayNoteCount;
    private Integer todaySubmitNoteUserCount;
    private Integer totalNoteCount;
}
