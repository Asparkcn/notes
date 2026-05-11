package cc.aspark.contentservice.model.vo.category;

import lombok.Data;

import java.util.List;

@Data
public class CategoryVO {
    private Long categoryId;
    private String name;
    private Long parentCategoryId;
    private List<ChildrenCategoryVO> children;

    @Data
    public static class ChildrenCategoryVO {
        private Long categoryId;
        private String name;
        private Long parentCategoryId;
    }
}
