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

    /**
     * 问答模式，缺省 NORMAL：
     * NORMAL 常速；DEEP 深度讲解（扩大多轮上下文窗口）；SEARCH 强制知识库检索（跳过 FAQ 直返）。
     */
    private String mode;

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

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
