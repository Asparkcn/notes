package cc.aspark.notificationservice.mapper;

import cc.aspark.notificationservice.model.entity.Message;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 消息Mapper接口
 */
public interface MessageMapper extends BaseMapper<Message> {
    /**
     * 标记消息为已读
     *
     * @param messageId 消息ID
     * @param userId    用户ID
     * @return 影响行数
     */
    int markAsRead(@Param("messageId") Long messageId, @Param("userId") Long userId);

    /**
     * 标记所有消息为已读
     *
     * @param userId 用户ID
     * @return 影响行数
     */
    int markAllAsRead(@Param("userId") Long userId);

    /**
     * 批量标记消息为已读
     */
    int markAsReadBatch(@Param("messageIds") List<Long> messageIds, @Param("userId") Long userId);

    /**
     * 统计未读消息数
     *
     * @param userId 用户ID
     * @return 未读消息数
     */
    Integer countUnread(@Param("userId") Long userId);

    /**
     * 删除消息
     *
     * @param messageId 消息ID
     * @param userId    用户ID
     * @return 影响行数
     */
    int deleteMessage(@Param("messageId") Long messageId, @Param("userId") Long userId);
}
