package com.scenic.guide.modules.stats.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.common.PageResult;
import com.scenic.guide.modules.chat.dto.MessageItem;
import com.scenic.guide.modules.chat.entity.Conversation;
import com.scenic.guide.modules.chat.entity.Message;
import com.scenic.guide.modules.chat.mapper.ConversationMapper;
import com.scenic.guide.modules.chat.mapper.MessageMapper;
import com.scenic.guide.modules.stats.dto.ConversationItem;
import com.scenic.guide.modules.stats.dto.PopularQuestion;
import com.scenic.guide.modules.stats.dto.SatisfactionData;
import com.scenic.guide.modules.stats.dto.StatsOverviewData;
import com.scenic.guide.modules.stats.mapper.StatsMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * StatsService 单测（T-V2-25）：概览空库口径、会话消息数派生、满意度取整与 0 评价、sources 解析容错。
 */
class StatsServiceTest {

    private ConversationMapper conversationMapper;
    private MessageMapper messageMapper;
    private StatsMapper statsMapper;
    private StatsService statsService;

    @BeforeEach
    void setUp() {
        conversationMapper = mock(ConversationMapper.class);
        messageMapper = mock(MessageMapper.class);
        statsMapper = mock(StatsMapper.class);
        statsService = new StatsService(conversationMapper, messageMapper, statsMapper, new ObjectMapper());
        when(statsMapper.hotQuestions(any(), any(), anyInt())).thenReturn(List.of());
    }

    private Conversation conversation(long id) {
        Conversation conversation = new Conversation();
        conversation.setId(id);
        conversation.setVisitorRef("游客" + id);
        conversation.setTitle("会话" + id);
        conversation.setCreatedAt(LocalDateTime.of(2026, 12, 7, 9, 0));
        conversation.setUpdatedAt(LocalDateTime.of(2026, 12, 7, 9, 30));
        return conversation;
    }

    private Message message(long id, long conversationId, String sources) {
        Message message = new Message();
        message.setId(id);
        message.setConversationId(conversationId);
        message.setRole("USER");
        message.setContent("怎么上大梧桐");
        message.setSources(sources);
        message.setCreatedAt(LocalDateTime.of(2026, 12, 7, 9, 5));
        return message;
    }

    @Test
    void overviewOnEmptyDatabaseReturnsZeroNotError() {
        // 新库/清库后运营看板不能让空值炸出来：会话数 0、满意度 null
        when(conversationMapper.selectCount(any())).thenReturn(null);
        when(statsMapper.satisfaction(any(), any())).thenReturn(null);

        StatsOverviewData data = statsService.overview(null, null);

        assertEquals(0L, data.getServiceCount());
        assertNull(data.getSatisfactionAvg());
    }

    @Test
    void overviewRoundsSatisfactionToOneDecimal() {
        when(conversationMapper.selectCount(any())).thenReturn(12L);
        when(statsMapper.satisfaction(any(), any())).thenReturn(new StatsMapper.SatisfactionRow(4.26, 30));

        StatsOverviewData data = statsService.overview(null, null);

        assertEquals(12L, data.getServiceCount());
        assertEquals(4.3, data.getSatisfactionAvg());
    }

    @Test
    void conversationsSkipMessageCountQueryWhenPageEmpty() {
        Page<Conversation> page = new Page<>(1, 10);
        page.setRecords(List.of());
        page.setTotal(0);
        when(conversationMapper.selectPage(any(), any())).thenReturn(page);

        PageResult<ConversationItem> result = statsService.conversations(null, null, 1, 10);

        assertTrue(result.getRecords().isEmpty());
        // 空页不该再打一次 messageCounts（IN () 会报错）
        verify(statsMapper, never()).messageCounts(any());
    }

    @Test
    void conversationsDeriveMessageCountAndDefaultToZero() {
        Page<Conversation> page = new Page<>(1, 10);
        page.setRecords(List.of(conversation(2), conversation(1)));
        page.setTotal(2);
        when(conversationMapper.selectPage(any(), any())).thenReturn(page);
        when(statsMapper.messageCounts(any())).thenReturn(
                List.of(new StatsMapper.MessageCountRow(2L, 6)));

        PageResult<ConversationItem> result = statsService.conversations(null, null, 1, 10);

        assertEquals(2, result.getRecords().size());
        assertEquals(6, result.getRecords().get(0).getMessageCount());
        // 没查到计数的会话按 0 处理，不能给 null 让前端显示「undefined 条」
        assertEquals(0, result.getRecords().get(1).getMessageCount());
        assertEquals("游客2", result.getRecords().get(0).getVisitorRef());
    }

    @Test
    void conversationMessagesThrowsWhenConversationMissing() {
        when(conversationMapper.selectById(404L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> statsService.conversationMessages(404L));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void conversationMessagesKeepsNullSourcesForBadJson() {
        when(conversationMapper.selectById(1L)).thenReturn(conversation(1));
        when(messageMapper.selectList(any())).thenReturn(List.of(
                message(11L, 1L,
                        "[{\"chunkId\":1,\"documentTitle\":\"梧桐山简介\",\"source\":\"intro.md\",\"snippet\":\"北路可推婴儿车\"}]"),
                message(12L, 1L, "{坏掉的 json")));

        List<MessageItem> items = statsService.conversationMessages(1L).getRecords();

        assertEquals(2, items.size());
        assertEquals(1, items.get(0).getSources().size());
        // 解析失败按「无来源」处理，不能把整条消息丢掉（历史数据里存过不认识的字段，
        // 例如早期版本的 docId；Jackson 未知字段默认报错，整段 sources 会降级为 null）
        assertNull(items.get(1).getSources());
        assertEquals("怎么上大梧桐", items.get(1).getContent());
    }

    @Test
    void satisfactionReturnsNullAverageWhenNoRating() {
        when(statsMapper.satisfaction(any(), any())).thenReturn(new StatsMapper.SatisfactionRow(null, 0));

        SatisfactionData data = statsService.satisfaction(null, null);

        assertNull(data.getSatisfactionAvg());
        assertEquals(0L, data.getCount());
    }

    @Test
    void satisfactionRoundsAverageWhenRated() {
        when(statsMapper.satisfaction(any(), any())).thenReturn(new StatsMapper.SatisfactionRow(3.44, 9));

        SatisfactionData data = statsService.satisfaction(null, null);

        assertEquals(3.4, data.getSatisfactionAvg());
        assertEquals(9L, data.getCount());
    }

    @Test
    void hotQuestionsMapsRowsAndCapsLimit() {
        when(statsMapper.hotQuestions(any(), any(), anyInt())).thenReturn(List.of(
                new StatsMapper.QuestionCount("怎么去大梧桐", 12),
                new StatsMapper.QuestionCount("停车停哪", 5)));

        List<PopularQuestion> questions = statsService.hotQuestions(null, null, 2).getRecords();

        assertEquals(2, questions.size());
        assertEquals("怎么去大梧桐", questions.get(0).getQuestion());
        assertEquals(12L, questions.get(0).getCount());
    }

    @Test
    void overviewIncludesTopQuestions() {
        when(conversationMapper.selectCount(any())).thenReturn(3L);
        when(statsMapper.satisfaction(any(), any())).thenReturn(null);
        when(statsMapper.hotQuestions(any(), any(), anyInt())).thenReturn(
                List.of(new StatsMapper.QuestionCount("几点闭园", 4)));

        StatsOverviewData data = statsService.overview(null, null);

        assertNotNull(data.getPopularQuestions());
        assertEquals(1, data.getPopularQuestions().size());
    }
}
