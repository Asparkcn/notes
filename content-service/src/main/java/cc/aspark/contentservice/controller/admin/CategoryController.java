package cc.aspark.contentservice.controller.admin;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.contentservice.model.dto.category.CreateCategoryBody;
import cc.aspark.contentservice.model.dto.category.UpdateCategoryBody;
import cc.aspark.contentservice.model.vo.category.CategoryVO;
import cc.aspark.contentservice.model.vo.category.CreateCategoryVO;
import cc.aspark.contentservice.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.Min;
import java.util.List;

@RestController("adminCategoryController")
@RequestMapping("/admin/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * 获取分类列表（管理员端）。
     *
     * @return 包含分类列表的响应。
     */
    @GetMapping
    public ApiResponse<List<CategoryVO>> categories() {
        return categoryService.categoryList();
    }

    /**
     * 创建新的分类。
     *
     * @param createCategoryBody 包含分类创建信息的请求体。
     * @return 包含创建成功的分类信息的响应。
     */
    @PostMapping
    public ApiResponse<CreateCategoryVO> createCategory(
            @Valid @RequestBody CreateCategoryBody createCategoryBody) {
        return categoryService.createCategory(createCategoryBody);
    }

    /**
     * 更新指定的分类信息。
     *
     * @param categoryId 分类ID，必须为正整数。
     * @param updateCategoryBody 包含更新信息的请求体。
     * @return 包含更新操作结果的响应。
     */
    @PatchMapping("/{categoryId}")
    public ApiResponse<EmptyVO> updateCategory(
            @Min(value = 1, message = "categoryId 必须为正整数") @PathVariable Long categoryId,
            @Valid @RequestBody UpdateCategoryBody updateCategoryBody) {
        return categoryService.updateCategory(categoryId, updateCategoryBody);
    }

    /**
     * 删除指定的分类。
     *
     * @param categoryId 分类ID，必须为正整数。
     * @return 包含删除操作结果的响应。
     */
    @DeleteMapping("/{categoryId}")
    public ApiResponse<EmptyVO> deleteCategory(
            @Min(value = 1, message = "categoryId 必须为正整数") @PathVariable Long categoryId) {
        return categoryService.deleteCategory(categoryId);
    }
}
