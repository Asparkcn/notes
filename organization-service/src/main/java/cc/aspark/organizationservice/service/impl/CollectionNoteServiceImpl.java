package cc.aspark.organizationservice.service.impl;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.organizationservice.mapper.CollectionNoteMapper;
import cc.aspark.organizationservice.model.entity.CollectionNote;
import cc.aspark.organizationservice.service.CollectionNoteService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CollectionNoteServiceImpl extends ServiceImpl<CollectionNoteMapper, CollectionNote>
        implements CollectionNoteService {

    private final CollectionNoteMapper collectionNoteMapper;

    @Override
    public ApiResponse<Set<Long>> findUserCollectedNoteIds(Long userId, List<Long> noteIds) {
        Set<Long> userCollectedNoteIds
                = collectionNoteMapper.findUserCollectedNoteIds(userId, noteIds);
        return ApiResponseUtil.success("success", userCollectedNoteIds);
    }

}
