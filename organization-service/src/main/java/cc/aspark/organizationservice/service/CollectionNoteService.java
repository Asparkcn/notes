package cc.aspark.organizationservice.service;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.organizationservice.model.entity.CollectionNote;
import com.baomidou.mybatisplus.extension.service.IService;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.util.List;
import java.util.Set;

public interface CollectionNoteService extends IService<CollectionNote> {
    /**
     * 查询用户收藏的笔记 Id
     *
     * @param userId 用户 ID
     * @param noteIds 查询的笔记 ID 列表范围
     * @return 返回 noteIds 中被用户收藏的笔记 ID
     */
    ApiResponse<Set<Long>> findUserCollectedNoteIds(@NotNull @Positive(message = "userId非法") Long userId, @NotNull @Valid List<@Positive(message = "noteIds非法") Long> noteIds);
}
