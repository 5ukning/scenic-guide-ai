package com.scenic.guide.modules.chat.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 提问请求，对应 api.yaml ChatRequest。
 * 游客身份由 Authorization Bearer Token 解析，无需在请求体中传入。
 */
public class ChatRequest {

    /** 会话 ID，首次提问可为空，由后端创建会话后返回。 */
    private Long conversationId;

    @NotBlank(message = "提问内容不能为空")
    private String question;

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }
}
