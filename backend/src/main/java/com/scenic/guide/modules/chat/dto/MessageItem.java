package com.scenic.guide.modules.chat.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 会话消息，对应 api.yaml MessageItem。
 */
public class MessageItem {

    private Long id;

    private Long conversationId;

    private String role;

    private String content;

    /** 来源片段；仅 ASSISTANT 消息有值，可为 null。 */
    private List<SourceRef> sources;

    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<SourceRef> getSources() {
        return sources;
    }

    public void setSources(List<SourceRef> sources) {
        this.sources = sources;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
