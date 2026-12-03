package com.scenic.guide.modules.stats.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scenic.guide.modules.stats.entity.Feedback;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 统计聚合 Mapper（M4）：热门问题、满意度、会话消息数均为聚合查询，走自定义 SQL。
 * 继承 BaseMapper 以符合主类 MapperScan 的 markerInterface 注册约定。
 */
@Mapper
public interface StatsMapper extends BaseMapper<Feedback> {

    /**
     * 热门问题：message 中 role=VISITOR 的内容分组计数，按 count 降序取 Top N。
     */
    @Select("""
            <script>
            SELECT content AS question, COUNT(*) AS cnt
            FROM message
            WHERE role = 'VISITOR'
            <if test="from != null">AND created_at &gt;= #{from}</if>
            <if test="to != null">AND created_at &lt;= #{to}</if>
            GROUP BY content
            ORDER BY cnt DESC
            LIMIT #{limit}
            </script>
            """)
    List<QuestionCount> hotQuestions(@Param("from") LocalDateTime from,
                                     @Param("to") LocalDateTime to,
                                     @Param("limit") int limit);

    /**
     * 满意度：AVG(feedback.rating) 与评价条数；无评价时 avg 为 null。
     */
    @Select("""
            <script>
            SELECT AVG(rating) AS avgRating, COUNT(*) AS cnt
            FROM feedback
            <where>
            <if test="from != null">created_at &gt;= #{from}</if>
            <if test="to != null"><if test="from != null">AND </if>created_at &lt;= #{to}</if>
            </where>
            </script>
            """)
    SatisfactionRow satisfaction(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /**
     * 批量统计会话消息条数（会话列表派生字段 messageCount）。
     */
    @Select("""
            <script>
            SELECT conversation_id AS conversationId, COUNT(*) AS cnt
            FROM message
            WHERE conversation_id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY conversation_id
            </script>
            """)
    List<MessageCountRow> messageCounts(@Param("ids") List<Long> ids);

    /** 热门问题行。 */
    record QuestionCount(String question, long cnt) {
    }

    /** 满意度行：avgRating 可能为 null（无评价）。 */
    record SatisfactionRow(Double avgRating, long cnt) {
    }

    /** 会话消息数行。 */
    record MessageCountRow(Long conversationId, long cnt) {
    }
}
