package com.scenic.guide.modules.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.chat.dto.ConversationUpdateRequest;
import com.scenic.guide.modules.chat.dto.VisitorConversationItem;
import com.scenic.guide.modules.chat.entity.Conversation;
import com.scenic.guide.modules.chat.entity.Message;
import com.scenic.guide.modules.chat.mapper.ConversationMapper;
import com.scenic.guide.modules.chat.mapper.MessageMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 游客端会话管理（M2）：历史会话列表、重命名、归档、删除。
 *
 * <p>所有操作都限定在当前登录游客自己的会话范围内，越权一律 403。</p>
 */
@Service
public class ConversationService {

    /** 未归档优先，其次按最近更新时间倒序。 */
    private static final int ARCHIVED_FLAG = 1;

    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;

    public ConversationService(ConversationMapper conversationMapper, MessageMapper messageMapper) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
    }

    /**
     * 当前游客的历史会话列表。
     *
     * @param keyword  关键词，匹配会话标题或消息正文，可为空
     * @param archived 归档筛选：true 仅归档 / false 仅未归档 / null 全部
     */
    public List<VisitorConversationItem> list(String keyword, Boolean archived) {
        String username = requireUsername();
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<Conversation>()
                .eq(Conversation::getVisitorRef, username);
        if (archived != null) {
            wrapper.eq(Conversation::getArchived, archived ? ARCHIVED_FLAG : 0);
        }
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.strip();
            Set<Long> matchedIds = messageMapper.selectList(
                            new LambdaQueryWrapper<Message>()
                                    .select(Message::getConversationId)
                                    .like(Message::getContent, trimmed))
                    .stream()
                    .map(Message::getConversationId)
                    .collect(Collectors.toSet());
            wrapper.and(w -> {
                w.like(Conversation::getTitle, trimmed);
                if (!matchedIds.isEmpty()) {
                    w.or().in(Conversation::getId, matchedIds);
                }
            });
        }
        wrapper.orderByAsc(Conversation::getArchived)
                .orderByDesc(Conversation::getUpdatedAt)
                .orderByDesc(Conversation::getId);
        List<Conversation> conversations = conversationMapper.selectList(wrapper);
        if (conversations.isEmpty()) {
            return List.of();
        }
        List<Long> ids = conversations.stream().map(Conversation::getId).toList();
        Map<Long, Long> counts = messageMapper.countByConversationIds(ids).stream()
                .collect(Collectors.toMap(MessageMapper.ConversationMessageStat::conversationId,
                        MessageMapper.ConversationMessageStat::total));
        Map<Long, String> lastMessages = messageMapper.lastMessageByConversationIds(ids).stream()
                .collect(Collectors.toMap(MessageMapper.ConversationLastMessage::conversationId,
                        MessageMapper.ConversationLastMessage::content));
        List<VisitorConversationItem> items = new ArrayList<>(conversations.size());
        for (Conversation conversation : conversations) {
            items.add(toItem(conversation,
                    counts.getOrDefault(conversation.getId(), 0L).intValue(),
                    lastMessages.get(conversation.getId())));
        }
        return items;
    }

    /** 重命名 / 归档 / 取消归档，只更新传入字段。 */
    @Transactional
    public VisitorConversationItem update(Long id, ConversationUpdateRequest request) {
        Conversation conversation = requireOwned(id);
        if (request.getTitle() != null) {
            String title = request.getTitle().strip();
            if (!StringUtils.hasText(title)) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "会话标题不能为空");
            }
            conversation.setTitle(title);
        }
        if (request.getArchived() != null) {
            conversation.setArchived(request.getArchived() ? ARCHIVED_FLAG : 0);
        }
        conversationMapper.updateById(conversation);
        int count = Math.toIntExact(messageMapper.selectCount(
                new LambdaQueryWrapper<Message>().eq(Message::getConversationId, id)));
        String lastMessage = lastMessageOf(id);
        return toItem(conversation, count, lastMessage);
    }

    /** 删除会话及其全部消息，不可恢复。 */
    @Transactional
    public void delete(Long id) {
        requireOwned(id);
        messageMapper.delete(new LambdaQueryWrapper<Message>().eq(Message::getConversationId, id));
        conversationMapper.deleteById(id);
    }

    // ---------- 内部逻辑 ----------

    private Conversation requireOwned(Long id) {
        String username = requireUsername();
        Conversation conversation = conversationMapper.selectById(id);
        if (conversation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        if (!username.equals(conversation.getVisitorRef())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作他人会话");
        }
        return conversation;
    }

    private String lastMessageOf(Long conversationId) {
        Message last = messageMapper.selectOne(new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .orderByDesc(Message::getId)
                .last("LIMIT 1"));
        return last == null ? null : last.getContent();
    }

    private VisitorConversationItem toItem(Conversation conversation, int messageCount, String lastMessage) {
        VisitorConversationItem item = new VisitorConversationItem();
        item.setId(conversation.getId());
        item.setTitle(conversation.getTitle());
        item.setLastMessage(lastMessage);
        item.setMessageCount(messageCount);
        item.setArchived(Integer.valueOf(ARCHIVED_FLAG).equals(conversation.getArchived()));
        item.setCreatedAt(conversation.getCreatedAt());
        item.setUpdatedAt(conversation.getUpdatedAt());
        return item;
    }

    private String requireUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication == null ? null : authentication.getName();
        if (!StringUtils.hasText(username)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "请先登录");
        }
        return username;
    }
}
