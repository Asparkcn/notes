package cc.aspark.searchservice.model.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;

@Data
public class SearchRequest {

    @NotBlank(message = "关键词不能为空")
    private String keyword;

    @Min(value = 1, message = "页码必须大于 0")
    private Integer page = 1;

    @Min(value = 1, message = "每页条数必须大于 0")
    @Max(value = 50, message = "每页最多查询 50 条")
    private Integer pageSize = 20;
}
