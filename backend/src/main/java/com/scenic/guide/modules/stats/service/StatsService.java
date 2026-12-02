package com.scenic.guide.modules.stats.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.chat.dto.MessageItem;
import com.scenic.guide.modules.chat.dto.MessageListData;
import com.scenic.guide.modules.chat.dto.SourceRef;
import com.scenic.guide.modules.chat.entity.Conversation;
import com.scenic.guide.modules.chat.entity.Message;
import com.scenic.guide.modules.chat.mapper.ConversationMapper;
import com.scenic.guide.modules.chat.mapper.MessageMapper;
import com.scenic.guide.modules.stats.dto.ConversationItem;
import com.scenic.guide.modules.stats.dto.PopularQuestion;
import com.scenic.guide.modules.stats.dto.SatisfactionData;
import com.scenic.guide.modules.stats.dto.StatsOverviewData;
import com.scenic.guide.modules.stats.mapper.StatsMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 统计业务逻辑（M4）：运营概览、会话列表（含消息数派生字段）、会话消息明细、
 * 热门问题、满意度。统计口径以 api.yaml StatsResponse 描述为准。
 */
@Service
public class StatsService {

    private static final Logger log = LoggerFactory.getLogger(StatsService.class);

    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;
    private final StatsMapper statsMapper;
    private final ObjectMapper objectMapper;

    public StatsService(ConversationMapper conversationMapper, MessageMapper messageMapper,
                        StatsMapper statsMapper, ObjectMapper objectMapper) {
        this.conversationMapper = conversationMapper;
        this.messageMapper = messageMapper;
        this.statsMapper = statsMapper;
        this.objectMapper = objectMapper;
    }

    /** 运营统计概览：会话数 + 热门问题 Top10 + 满意度均值。 */
    public StatsOverviewData overview(LocalDateTime from, LocalDateTime to) {
        Long serviceCount = conversationMapper.selectCount(
                new LambdaQueryWrapper<Conversation>()
                        .ge(from != null, Conversation::getCreatedAt, from)
                        .le(to != null, Conversation::getCreatedAt, to));
        List<PopularQuestion> popularQuestions = hotQuestions(from, to, 10).getRecords();
        StatsMapper.SatisfactionRow row = statsMapper.satisfaction(from, to);
        Double avg = row == null ? null : roundSatisfaction(row.avgRating());
        return new StatsOverviewData(serviceCount == null ? 0 : serviceCount,
                popularQuestions, avg);
    }

    /** 分页查询会话列表（时间正序对齐 id 倒序取最新在前），messageCount 为派生字段。 */
    public PageResult<ConversationItem> conversations(LocalDateTime from, LocalDateTime to, int current, int size) {
        Page<Conversation> page = conversationMapper.selectPage(new Page<>(current, size),
                new LambdaQueryWrapper<Conversation>()
                        .ge(from != null, Conversation::getCreatedAt, from)
                        .le(to != null, Conversation::getCreatedAt, to)
                        .orderByDesc(Conversation::getId));
        List<Long> ids = page.getRecords().stream().map(Conversation::getId).toList();
        Map<Long, Long> counts = ids.isEmpty() ? Map.of()
                : statsMapper.messageCounts(ids).stream()
                        .collect(Collectors.toMap(StatsMapper.MessageCountRow::conversationId,
                                StatsMapper.MessageCountRow::cnt));
        List<ConversationItem> records = page.getRecords().stream()
                .map(c -> toItem(c, counts.getOrDefault(c.getId(), 0L).intValue()))
                .toList();
        return PageResult.of(records, page.getTotal(), current, size);
    }

    /** 会话消息明细（管理端视角，不做归属校验），按时间正序。 */
    public MessageListData conversationMessages(Long conversationId) {
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        List<Message> messages = messageMapper.selectList(
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getConversationId, conversationId)
                        .orderByAsc(Message::getId));
        List<MessageItem> records = messages.stream().map(this::toItem).toList();
        return new MessageListData(conversationId, records);
    }

    /** 热门问题统计，按 count 降序取 Top limit。 */
    public PageResult<PopularQuestion> hotQuestions(LocalDateTime from, LocalDateTime to, int limit) {
        List<PopularQuestion> records = statsMapper.hotQuestions(from, to, limit).stream()
                .map(row -> new PopularQuestion(row.question(), row.cnt()))
                .toList();
        return PageResult.of(records, records.size(), 1, limit);
    }

    /** 满意度统计：AVG(rating)，无评价为 null。 */
    public SatisfactionData satisfaction(LocalDateTime from, LocalDateTime to) {
        StatsMapper.SatisfactionRow row = statsMapper.satisfaction(from, to);
        if (row == null || row.cnt() == 0) {
            return new SatisfactionData(null, 0);
        }
        return new SatisfactionData(roundSatisfaction(row.avgRating()), row.cnt());
    }

    // ---------- 内部逻辑 ----------

    /** 满意度保留 1 位小数，与前端展示一致。 */
    private Double roundSatisfaction(Double value) {
        if (value == null) {
            return null;
        }
        return Math.round(value * 10) / 10.0;
    }

    private ConversationItem toItem(Conversation conversation, int messageCount) {
        ConversationItem item = new ConversationItem();
        item.setId(conversation.getId());
        item.setVisitorRef(conversation.getVisitorRef());
        item.setTitle(conversation.getTitle());
        item.setMessageCount(messageCount);
        item.setCreatedAt(conversation.getCreatedAt());
        item.setUpdatedAt(conversation.getUpdatedAt());
        return item;
    }

    private MessageItem toItem(Message message) {
        MessageItem item = new MessageItem();
        item.setId(message.getId());
        item.setConversationId(message.getConversationId());
        item.setRole(message.getRole());
        item.setContent(message.getContent());
        item.setSources(parseSources(message.getSources()));
        item.setCreatedAt(message.getCreatedAt());
        return item;
    }

    private List<SourceRef> parseSources(String json) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<SourceRef>>() {
            });
        } catch (Exception e) {
            log.warn("解析 sources 失败: {}", json);
            return null;
        }
    }
}
