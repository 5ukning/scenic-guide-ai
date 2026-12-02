package com.scenic.guide.modules.chat.dto;

import java.util.List;

/**
 * 会话消息列表 data，对应 api.yaml MessageListResponse.data。
 */
public class MessageListData {

    private Long conversationId;

    private List<MessageItem> records;

    public MessageListData() {
    }

    public MessageListData(Long conversationId, List<MessageItem> records) {
        this.conversationId = conversationId;
        this.records = records;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public List<MessageItem> getRecords() {
        return records;
    }

    public void setRecords(List<MessageItem> records) {
        this.records = records;
    }
}
