package cc.aspark.contentservice.mapper;

import cc.aspark.contentservice.model.entity.CommentLike;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 评论点赞Mapper接口
 */
public interface CommentLikeMapper extends BaseMapper<CommentLike> {

    /**
     * 查询用户点赞的评论ID列表
     *
     * @param userId 用户ID
     * @param commentIds 评论ID列表
     * @return 用户点赞的评论ID集合
     */
    Set<Long> findUserLikedCommentIds(@Param("userId") Long userId,
                                       @Param("commentIds") List<Long> commentIds);


} 