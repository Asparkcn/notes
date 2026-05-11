package cc.aspark.analyticsservice.model.dto;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
public class StatisticQueryParam {
    @NotNull(message = "page 不能为空")
    @Min(value = 1, message = "page 必须为正整数")
    private Integer page;

    @NotNull(message = "pageSize 不能为空")
    @Min(value = 1, message = "pageSize 必须为正整数")
    private Integer pageSize;
}
