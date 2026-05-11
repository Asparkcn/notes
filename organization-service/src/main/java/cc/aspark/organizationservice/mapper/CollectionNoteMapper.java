package cc.aspark.organizationservice.mapper;

import cc.aspark.organizationservice.model.entity.CollectionNote;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

public interface CollectionNoteMapper extends BaseMapper<CollectionNote> {
    /**
     * 查询用户收藏的笔记 ID 列表
     *
     * @param userId  用户 ID
     * @param noteIds 笔记 ID 列表
     * @return 用户收藏的笔记 ID 列表
     */
    Set<Long> findUserCollectedNoteIds(
            @Param("userId") Long userId,
            @Param("noteIds") List<Long> noteIds
    );

    /**
     * 筛选出所给的收藏夹 ID 列表中，收藏了 noteId 对应的 note 的记录
     *
     * @param noteId        笔记 ID
     * @param collectionIds 收藏夹 ID 列表
     * @return 筛选结果
     */
    Set<Long> filterCollectionIdsByNoteId(
            @Param("noteId") Long noteId,
            @Param("collectionIds") List<Long> collectionIds);

    /**
     * 插入记录
     *
     * @param collectionNote 收藏笔记记录
     * @return 插入记录数
     */
    int insert(CollectionNote collectionNote);

    /**
     * 根据 collectionId 删除记录
     *
     * @param collectionId 收藏夹 ID
     * @return 删除记录数
     */
    int deleteByCollectionId(@Param("collectionId") Long collectionId);

    /**
     * 根据 collectionId 和 noteId 删除记录
     *
     * @param collectionId 收藏夹 ID
     * @param noteId       笔记 ID
     * @return 删除记录数
     */
    int deleteByCollectionIdAndNoteId(
            @Param("collectionId") Long collectionId,
            @Param("noteId") Long noteId);
}
