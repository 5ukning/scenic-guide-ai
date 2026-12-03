package com.scenic.guide.modules.stats.service;

import com.scenic.guide.common.BusinessException;
import com.scenic.guide.common.ErrorCode;
import com.scenic.guide.modules.chat.entity.Conversation;
import com.scenic.guide.modules.chat.mapper.ConversationMapper;
import com.scenic.guide.modules.stats.dto.FeedbackRequest;
import com.scenic.guide.modules.stats.dto.FeedbackResult;
import com.scenic.guide.modules.stats.entity.Feedback;
import com.scenic.guide.modules.stats.mapper.FeedbackMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 满意度评价业务逻辑（M4）：仅校验会话存在性与评分范围，不校验完成状态。
 */
@Service
public class FeedbackService {

    private final FeedbackMapper feedbackMapper;
    private final ConversationMapper conversationMapper;

    public FeedbackService(FeedbackMapper feedbackMapper, ConversationMapper conversationMapper) {
        this.feedbackMapper = feedbackMapper;
        this.conversationMapper = conversationMapper;
    }

    /** 提交会话满意度评价，对应 api.yaml submitFeedback。 */
    public FeedbackResult submit(FeedbackRequest request) {
        Conversation conversation = conversationMapper.selectById(request.getConversationId());
        if (conversation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        int rating = request.getRating();
        if (rating < 1 || rating > 5) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "评分需在 1~5 之间");
        }
        Feedback feedback = new Feedback();
        feedback.setConversationId(request.getConversationId());
        feedback.setRating(rating);
        feedback.setCreatedAt(LocalDateTime.now());
        feedbackMapper.insert(feedback);
        return new FeedbackResult(feedback.getId());
    }
}
