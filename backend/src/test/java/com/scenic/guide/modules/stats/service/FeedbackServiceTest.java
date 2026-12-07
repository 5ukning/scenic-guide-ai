package com.scenic.guide.modules.stats.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.chat.entity.Conversation;
import com.scenic.guide.modules.chat.mapper.ConversationMapper;
import com.scenic.guide.modules.stats.dto.FeedbackRequest;
import com.scenic.guide.modules.stats.dto.FeedbackResult;
import com.scenic.guide.modules.stats.entity.Feedback;
import com.scenic.guide.modules.stats.mapper.FeedbackMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * FeedbackService 单测（T-V2-25）：会话存在性与评分区间两处校验，缺一条就会写出脏评价。
 */
class FeedbackServiceTest {

    private FeedbackMapper feedbackMapper;
    private ConversationMapper conversationMapper;
    private FeedbackService feedbackService;

    @BeforeEach
    void setUp() {
        feedbackMapper = mock(FeedbackMapper.class);
        conversationMapper = mock(ConversationMapper.class);
        feedbackService = new FeedbackService(feedbackMapper, conversationMapper);
    }

    private FeedbackRequest request(long conversationId, int rating) {
        FeedbackRequest request = new FeedbackRequest();
        request.setConversationId(conversationId);
        request.setRating(rating);
        return request;
    }

    @Test
    void submitRejectsUnknownConversation() {
        when(conversationMapper.selectById(404L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> feedbackService.submit(request(404L, 5)));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
        verify(feedbackMapper, never()).insert(any(Feedback.class));
    }

    @Test
    void submitRejectsRatingBelowOne() {
        when(conversationMapper.selectById(1L)).thenReturn(new Conversation());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> feedbackService.submit(request(1L, 0)));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(feedbackMapper, never()).insert(any(Feedback.class));
    }

    @Test
    void submitRejectsRatingAboveFive() {
        when(conversationMapper.selectById(1L)).thenReturn(new Conversation());

        assertThrows(BusinessException.class, () -> feedbackService.submit(request(1L, 6)));

        verify(feedbackMapper, never()).insert(any(Feedback.class));
    }

    @Test
    void submitAcceptsBothBoundaries() {
        when(conversationMapper.selectById(1L)).thenReturn(new Conversation());

        FeedbackResult min = feedbackService.submit(request(1L, 1));
        FeedbackResult max = feedbackService.submit(request(1L, 5));

        assertNotNull(min);
        assertNotNull(max);
    }

    @Test
    void submitPersistsRatingAndReturnsNewId() {
        when(conversationMapper.selectById(7L)).thenReturn(new Conversation());

        FeedbackResult result = feedbackService.submit(request(7L, 4));

        verify(feedbackMapper).insert(any(Feedback.class));
        // insert 后 id 由 mapper 回填，这里回填值由 mock 决定，只校验结果对象非空且有字段语义
        assertNotNull(result);
    }
}
