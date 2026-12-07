package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;

/**
 * 版本链中的单个版本摘要（api.yaml TripPlanVersion）。
 */
public class TripPlanVersion {

    /** 计划 ID */
    private Long planId;

    /** 版本号 */
    private Integer version;

    /** 派生自 */
    private Long basedOnId;

    /** 方案名 */
    private String name;

    /** 状态 */
    private String status;

    /** 变更原因 */
    private String reason;

    /** 分队标记 */
    private String groupTag;

    /** 总里程 */
    private Integer totalDistanceM;

    /** 累计爬升 */
    private Integer totalAscentM;

    /** 预计耗时 */
    private Integer totalDurationMin;

    /** 创建时间 */
    private LocalDateTime createdAt;

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public Long getBasedOnId() {
        return basedOnId;
    }

    public void setBasedOnId(Long basedOnId) {
        this.basedOnId = basedOnId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getGroupTag() {
        return groupTag;
    }

    public void setGroupTag(String groupTag) {
        this.groupTag = groupTag;
    }

    public Integer getTotalDistanceM() {
        return totalDistanceM;
    }

    public void setTotalDistanceM(Integer totalDistanceM) {
        this.totalDistanceM = totalDistanceM;
    }

    public Integer getTotalAscentM() {
        return totalAscentM;
    }

    public void setTotalAscentM(Integer totalAscentM) {
        this.totalAscentM = totalAscentM;
    }

    public Integer getTotalDurationMin() {
        return totalDurationMin;
    }

    public void setTotalDurationMin(Integer totalDurationMin) {
        this.totalDurationMin = totalDurationMin;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
