package cc.aspark.contentservice.mapper;

import cc.aspark.contentservice.model.entity.Note;
import cc.aspark.contentservice.model.vo.note.NoteHeatMapItem;
import cc.aspark.contentservice.model.vo.note.NoteRankListItem;
import cc.aspark.contentservice.model.vo.note.Top3Count;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;


@Mapper
public interface NoteMapper extends BaseMapper<Note> {


    /**
     * 根据用户ID和问题ID列表，过滤出用户已完成的问题ID列表
     *
     * @param authorId    用户ID，用于标识特定用户
     * @param questionIds 问题ID列表，表示待查询的问题范围
     * @return 用户已完成的问题ID列表，如果用户未完成任何问题，则返回空集合
     */
    Set<Long> filterFinishedQuestionIdsByUser(@Param("authorId") Long authorId,
                                                 @Param("questionIds") List<Long> questionIds);


    /**
     * 每日笔记提交数排行榜
     *
     * @return 排行榜数组
     */
    List<NoteRankListItem> submitNoteRank();

    /**
     * 提交热力图
     *
     * @return 用户提交热力图信息
     */
    List<NoteHeatMapItem> submitNoteHeatMap(@Param("authorId") Long authorId);

    /**
     * 用户提交 top3Count
     *
     * @return 用户提交 top3Count
     */
    Top3Count submitNoteTop3Count(@Param("authorId") Long authorId);

    /**
     * 当日笔记数
     *
     * @return 当日笔记数
     */
    int getTodayNoteCount();

    /**
     * 当日提交笔记人数
     * @return 当日提交笔记人数
     */
    int getTodaySubmitNoteUserCount();

    /**
     * 笔记总数
     * @return 笔记总数
     */
    int getTotalNoteCount();

}
