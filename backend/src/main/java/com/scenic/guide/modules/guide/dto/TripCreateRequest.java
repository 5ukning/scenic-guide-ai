package com.scenic.guide.modules.guide.dto;

/**
 * 创建行程请求（api.yaml TripCreateRequest）。
 */
public class TripCreateRequest {

    /** 入口节点 ID */
    private Long entryId;

    public Long getEntryId() {
        return entryId;
    }

    public void setEntryId(Long entryId) {
        this.entryId = entryId;
    }
}
