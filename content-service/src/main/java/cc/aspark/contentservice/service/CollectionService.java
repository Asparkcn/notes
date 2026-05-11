package cc.aspark.contentservice.service;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.contentservice.model.dto.collection.CollectionQueryParams;
import cc.aspark.contentservice.model.dto.collection.CreateCollectionBody;
import cc.aspark.contentservice.model.dto.collection.UpdateCollectionBody;
import cc.aspark.contentservice.model.entity.Collection;
import cc.aspark.contentservice.model.vo.collection.CollectionVO;
import cc.aspark.contentservice.model.vo.collection.CreateCollectionVO;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Transactional
public interface CollectionService extends IService<Collection> {
    /**
     * 获取收藏夹列表
     *
     * @param queryParams 收藏夹查询参数
     * @return 收藏夹列表
     */
    ApiResponse<List<CollectionVO>> getCollections(CollectionQueryParams queryParams);

    /**
     * 创建收藏夹
     *
     * @param requestBody 收藏夹信息
     * @return 收藏夹信息，包含收藏夹 Id
     */
    ApiResponse<CreateCollectionVO> createCollection(CreateCollectionBody requestBody);

    /**
     * 删除收藏夹
     * @param collectionId 收藏夹 Id
     * @return 占位
     */
    ApiResponse<EmptyVO> deleteCollection(Long collectionId);

    /**
     * 批量收藏或者取消收藏笔记
     * @param requestBody 包含收藏夹 Id 和笔记 Id 的对象
     *                    action 为 create 时为收藏，为 delete 时为取消收藏
     * @return 占位
     */
    ApiResponse<EmptyVO> batchModifyCollection(UpdateCollectionBody requestBody);
}
