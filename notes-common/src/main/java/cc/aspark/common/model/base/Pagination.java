package cc.aspark.common.model.base;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class Pagination {
    private long page;  // 当前页码
    private long pageSize;  // 每页显示的记录数
    private long total;  // 总记录数
}
