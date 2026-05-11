package cc.aspark.contentservice.controller.user;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.contentservice.model.vo.category.CategoryVO;
import cc.aspark.contentservice.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * 获取分类列表（用户端）。
     *
     * @return 包含分类列表的响应。
     */
    @GetMapping
    public ApiResponse<List<CategoryVO>> userCategories() {
        return categoryService.categoryList();
    }
}
