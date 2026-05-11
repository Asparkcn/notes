package cc.aspark.contentservice.mapper;

import cc.aspark.contentservice.model.entity.QuestionListItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface QuestionListItemMapper extends BaseMapper<QuestionListItem> {

    /**
     * 根据题单ID获取下一个序号
     *
     * @param questionListId 题单的ID
     * @return 返回下一个序号
     */
    int nextRank(Long questionListId);

    /**
     * 更新题单项的序号
     *
     * @param questionListItem 新顺序的题单项
     * @return 影响的行数，表示更新操作是否成功
     */
    int updateQuestionRank(QuestionListItem questionListItem);
}
