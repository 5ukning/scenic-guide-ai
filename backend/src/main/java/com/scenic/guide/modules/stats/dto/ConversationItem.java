package com.scenic.guide.modules.stats.dto;

import java.time.LocalDateTime;

/**
 * 会话摘要，对应 api.yaml ConversationItem；messageCount 为派生字段。
 */
public class ConversationItem {

    private Long id;

    private String visitorRef;

    private String title;

    private Integer messageCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getVisitorRef() {
        return visitorRef;
    }

    public void setVisitorRef(String visitorRef) {
        this.visitorRef = visitorRef;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getMessageCount() {
        return messageCount;
    }

    public void setMessageCount(Integer messageCount) {
        this.messageCount = messageCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
