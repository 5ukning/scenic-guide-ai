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

    /**
     * 可选：行进页「问一句」带上的行程上下文，用于回答「还有多远」「该不该折返」这类问题。
     *
     * <p>行程不属于当前游客时静默忽略，不抛错——对话不该因为上下文取不到就整段不可用。</p>
     */
    private Long tripId;

    /** 可选：分队后指明问的是哪一队。 */
    private Long planId;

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

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
