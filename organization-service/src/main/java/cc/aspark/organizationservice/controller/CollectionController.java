package cc.aspark.organizationservice.controller;

import cc.aspark.common.anno.NeedLogin;
import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.organizationservice.model.dto.collection.CollectionQueryParams;
import cc.aspark.organizationservice.model.dto.collection.CreateCollectionBody;
import cc.aspark.organizationservice.model.dto.collection.UpdateCollectionBody;
import cc.aspark.organizationservice.model.vo.collection.CollectionVO;
import cc.aspark.organizationservice.model.vo.collection.CreateCollectionVO;
import cc.aspark.organizationservice.service.CollectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.Min;
import java.util.List;

@RestController
@RequestMapping("/collections")
@RequiredArgsConstructor
public class CollectionController {

    private final CollectionService collectionService;

    /**
     * 获取收藏夹列表接口
     *
     * @param queryParams 查询参数
     * @return 收藏夹列表
     */
    @NeedLogin
    @GetMapping
    public ApiResponse<List<CollectionVO>> getCollections(
            @Valid
            CollectionQueryParams queryParams) {
        return collectionService.getCollections(queryParams);
    }

    /**
     * 创建收藏夹接口
     *
     * @param requestBody 创建收藏夹请求体
     * @return 创建结果，如果成功则包含收藏夹 ID
     */
    @NeedLogin
    @PostMapping
    public ApiResponse<CreateCollectionVO> createCollection(
            @Valid
            @RequestBody
            CreateCollectionBody requestBody) {
        return collectionService.createCollection(requestBody);
    }

    /**
     * 删除收藏夹接口
     *
     * @param collectionId 收藏夹 ID
     * @return 返回删除结果
     */
    @NeedLogin
    @DeleteMapping("/{collectionId}")
    public ApiResponse<EmptyVO> deleteCollection(
            @PathVariable
            @Min(value = 1, message = "collectionId 必须为正整数")
            Long collectionId) {
        return collectionService.deleteCollection(collectionId);
    }

    /**
     * 批量修改收藏夹接口
     *
     * @param collectionBody 收藏夹 ID
     * @return 返回修改结果
     */
    @NeedLogin
    @PostMapping("/batch")
    public ApiResponse<EmptyVO> batchModifyCollection(
            @Valid
            @RequestBody
            UpdateCollectionBody collectionBody) {
        return collectionService.batchModifyCollection(collectionBody);
    }
}
