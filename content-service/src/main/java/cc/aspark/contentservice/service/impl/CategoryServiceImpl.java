package cc.aspark.contentservice.service.impl;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.contentservice.mapper.CategoryMapper;
import cc.aspark.contentservice.model.dto.category.CreateCategoryBody;
import cc.aspark.contentservice.model.dto.category.UpdateCategoryBody;
import cc.aspark.contentservice.model.entity.Category;
import cc.aspark.contentservice.model.entity.Question;
import cc.aspark.contentservice.model.vo.category.CategoryVO;
import cc.aspark.contentservice.model.vo.category.CreateCategoryVO;
import cc.aspark.contentservice.service.CategoryService;
import cc.aspark.contentservice.service.QuestionService;
import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category>
        implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final QuestionService questionService;

    public List<CategoryVO> buildCategoryTree() {
        // 获取所有分类
        List<Category> categories = list();

        // 构建父分类的 Map，用于快速查找
        Map<Long, CategoryVO> categoryMap = new HashMap<>();

        // 初始化父分类和子分类
        categories.forEach(category -> {
            if (category.getParentCategoryId() == 0) {
                // 父分类
                CategoryVO categoryVO = BeanUtil.copyProperties(category, CategoryVO.class);
                categoryVO.setChildren(new ArrayList<>());
                categoryMap.put(category.getCategoryId(), categoryVO);
            } else {
                // 子分类
                CategoryVO.ChildrenCategoryVO childrenCategoryVO = BeanUtil.copyProperties(category, CategoryVO.ChildrenCategoryVO.class);

                // 将子分类加入对应父分类的 children 列表
                CategoryVO parentCategory = categoryMap.get(category.getParentCategoryId());
                if (parentCategory != null) {
                    parentCategory.getChildren().add(childrenCategoryVO);
                }
            }
        });
        // 构建根分类列表
        return new ArrayList<>(categoryMap.values());
    }

    @Override
    public ApiResponse<List<CategoryVO>> categoryList() {
        return ApiResponseUtil.success("获取分类列表成功", buildCategoryTree());
    }

    @Override
    @Transactional
    public ApiResponse<EmptyVO> deleteCategory(Long categoryId) throws RuntimeException {
        // 找出分类 Id = categoryId
        // 或者 parentCategoryId 是 categoryId 的分类
        List<Category> categories = lambdaQuery()
                .eq(Category::getCategoryId, categoryId)
                .or()
                .eq(Category::getParentCategoryId, categoryId)
                .list();

        if (categories.isEmpty()) {
            return ApiResponseUtil.error("分类 Id 非法");
        }

        // 获取这些分类的 Ids
        List<Long> categoryIds = categories.stream()
                .map(Category::getCategoryId)
                .toList();

        // 批量删除所有分类
        try {
            int deleteCount = categoryMapper.deleteByIds(categoryIds);
            if (deleteCount != categoryIds.size()) {
                throw new RuntimeException("删除分类失败");
            }
            // 删除这些分类下的所有题目
            questionService.lambdaUpdate().in(Question::getCategoryId, categoryIds).remove();
            return ApiResponseUtil.success("删除分类成功");
        } catch (Exception e) {
            // 这里不能处理异常，需要抛出异常，让事务自动回滚
            throw new RuntimeException("删除分类失败");
        }
    }

    @Override
    public ApiResponse<CreateCategoryVO> createCategory(CreateCategoryBody categoryBody) {

        if (categoryBody.getParentCategoryId() != 0) {
            Category parent = categoryMapper.selectById(categoryBody.getParentCategoryId());
            if (parent == null) {
                return ApiResponseUtil.error("父分类 Id 不存在");
            }
        }

        Category category = BeanUtil.copyProperties(categoryBody, Category.class);
        category.setUpdatedAt(LocalDateTime.now());
        category.setCreatedAt(LocalDateTime.now());

        // 插入分类
        try {
            categoryMapper.insert(category);
            return ApiResponseUtil.success("创建分类成功", new CreateCategoryVO(category.getCategoryId()));
        } catch (Exception e) {
            return ApiResponseUtil.error("创建分类失败");
        }
    }

    @Override
    public ApiResponse<EmptyVO> updateCategory(Long categoryId, UpdateCategoryBody categoryBody) {

        Category category = categoryMapper.selectById(categoryId);

        if (category == null) {
            return ApiResponseUtil.error("分类 Id 不存在");
        }

        category.setName(categoryBody.getName());
        category.setUpdatedAt(LocalDateTime.now());

        try {
            categoryMapper.updateById(category);
            return ApiResponseUtil.success("更新分类成功");
        } catch (Exception e) {
            return ApiResponseUtil.error("更新分类失败");
        }
    }
}
