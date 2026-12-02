package com.scenic.guide.modules.chat.dto;

import java.util.List;

/**
 * 提问响应 data，对应 api.yaml ChatResponse.data。
 */
public class ChatAnswerData {

    private Long conversationId;

    private String answer;

    private List<SourceRef> sources;

    public ChatAnswerData() {
    }

    public ChatAnswerData(Long conversationId, String answer, List<SourceRef> sources) {
        this.conversationId = conversationId;
        this.answer = answer;
        this.sources = sources;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public List<SourceRef> getSources() {
        return sources;
    }

    public void setSources(List<SourceRef> sources) {
        this.sources = sources;
    }
}
