package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;

/**
 * 变更记录（api.yaml PlanChangeItem）。
 */
public class PlanChangeItem {

    /** 版本号 */
    private Integer version;

    /** 变更原因 */
    private String reason;

    /** 版本方案名 */
    private String name;

    /** 创建时间 */
    private LocalDateTime createdAt;

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
