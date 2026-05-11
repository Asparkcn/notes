package cc.aspark.contentservice.mapper;

import cc.aspark.contentservice.model.entity.Question;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface QuestionMapper extends BaseMapper<Question> {

    /**
     * 根据关键字搜索问题
     *
     * @param keyword 关键字，用于匹配问题标题或内容
     * @return 匹配关键字的问题列表
     */
    List<Question> findByKeyword(@Param("keyword") String keyword);

}
