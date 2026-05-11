package cc.aspark.contentservice.service;

import cc.aspark.common.model.base.ApiResponse;
import cc.aspark.common.model.base.EmptyVO;
import cc.aspark.contentservice.model.entity.NoteLike;
import com.baomidou.mybatisplus.extension.service.IService;


public interface NoteLikeService extends IService<NoteLike> {

    /**
     * 点赞笔记
     *
     * @param noteId 笔记的唯一标识符
     * @return 返回一个包含操作结果的ApiResponse对象
     */
    ApiResponse<EmptyVO> likeNote(Long noteId);

    /**
     * 取消点赞笔记
     *
     * @param noteId 笔记的唯一标识符
     * @return 返回一个包含操作结果的ApiResponse对象
     */
    ApiResponse<EmptyVO> unlikeNote(Long noteId);
}
