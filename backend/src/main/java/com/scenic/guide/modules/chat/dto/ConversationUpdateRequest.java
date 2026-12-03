package com.scenic.guide.modules.chat.dto;

import jakarta.validation.constraints.Size;

/**
 * 会话更新请求：标题与归档标记均可选，只更新传入的字段。
 */
public class ConversationUpdateRequest {

    @Size(max = 200, message = "会话标题最多 200 字")
    private String title;

    private Boolean archived;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Boolean getArchived() {
        return archived;
    }

    public void setArchived(Boolean archived) {
        this.archived = archived;
    }
}
