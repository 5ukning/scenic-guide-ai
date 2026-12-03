package com.scenic.guide.modules.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scenic.guide.modules.chat.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * message 表 Mapper。
 *
 * <p>会话列表需要「消息数 + 最后一条消息」两个派生字段，这里用两条批量查询完成，
 * 避免按会话逐条查询造成 N+1。</p>
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {

    /** 按会话 ID 批量统计消息条数。 */
    @Select("""
            <script>
            SELECT conversation_id AS conversationId, COUNT(*) AS total
            FROM message
            WHERE conversation_id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY conversation_id
            </script>
            """)
    List<ConversationMessageStat> countByConversationIds(@Param("ids") List<Long> ids);

    /** 按会话 ID 批量取最后一条消息正文（依赖自增主键单调递增）。 */
    @Select("""
            <script>
            SELECT m.conversation_id AS conversationId, m.content AS content
            FROM message m
            JOIN (
                SELECT MAX(id) AS max_id
                FROM message
                WHERE conversation_id IN
                <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
                GROUP BY conversation_id
            ) latest ON m.id = latest.max_id
            </script>
            """)
    List<ConversationLastMessage> lastMessageByConversationIds(@Param("ids") List<Long> ids);

    /** 会话消息数。 */
    record ConversationMessageStat(Long conversationId, Long total) {
    }

    /** 会话最后一条消息。 */
    record ConversationLastMessage(Long conversationId, String content) {
    }
}
