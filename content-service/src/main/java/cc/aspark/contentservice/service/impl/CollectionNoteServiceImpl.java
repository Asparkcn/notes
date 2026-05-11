package cc.aspark.contentservice.service.impl;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.utils.ApiResponseUtil;
import cc.aspark.contentservice.mapper.CollectionNoteMapper;
import cc.aspark.contentservice.model.entity.CollectionNote;
import cc.aspark.contentservice.service.CollectionNoteService;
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
