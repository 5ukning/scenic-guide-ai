package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;

/**
 * 行程摘要（api.yaml TripItem）。
 */
public class TripItem {

    /** 行程 ID */
    private Long tripId;

    /** 游客 ID */
    private Long visitorId;

    /** 入口节点 ID */
    private Long entryPoiId;

    /** 入口节点编号 */
    private String entryNodeCode;

    /** 入口节点名称 */
    private String entryName;

    /** 开始时间 */
    private LocalDateTime startAt;

    /** 结束时间 */
    private LocalDateTime endAt;

    /** 状态 */
    private String state;

    /** 变更次数 */
    private Integer changeCount;

    /** 决策卡次数 */
    private Integer decisionCount;

    /** 版本数 */
    private Integer planCount;

    /** 最新版本计划名 */
    private String latestPlanName;

    /** 最新版本号 */
    private Integer latestVersion;

    /** 最新版本状态 */
    private String latestPlanStatus;

    /** 最新版本总里程（米） */
    private Integer latestTotalDistanceM;

    /** 最新版本总耗时（分钟） */
    private Integer latestTotalDurationMin;

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public Long getVisitorId() {
        return visitorId;
    }

    public void setVisitorId(Long visitorId) {
        this.visitorId = visitorId;
    }

    public Long getEntryPoiId() {
        return entryPoiId;
    }

    public void setEntryPoiId(Long entryPoiId) {
        this.entryPoiId = entryPoiId;
    }

    public String getEntryNodeCode() {
        return entryNodeCode;
    }

    public void setEntryNodeCode(String entryNodeCode) {
        this.entryNodeCode = entryNodeCode;
    }

    public String getEntryName() {
        return entryName;
    }

    public void setEntryName(String entryName) {
        this.entryName = entryName;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public void setEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public Integer getChangeCount() {
        return changeCount;
    }

    public void setChangeCount(Integer changeCount) {
        this.changeCount = changeCount;
    }

    public Integer getDecisionCount() {
        return decisionCount;
    }

    public void setDecisionCount(Integer decisionCount) {
        this.decisionCount = decisionCount;
    }

    public String getLatestPlanName() {
        return latestPlanName;
    }

    public void setLatestPlanName(String latestPlanName) {
        this.latestPlanName = latestPlanName;
    }

    public Integer getLatestVersion() {
        return latestVersion;
    }

    public void setLatestVersion(Integer latestVersion) {
        this.latestVersion = latestVersion;
    }

    public String getLatestPlanStatus() {
        return latestPlanStatus;
    }

    public void setLatestPlanStatus(String latestPlanStatus) {
        this.latestPlanStatus = latestPlanStatus;
    }

    public Integer getLatestTotalDistanceM() {
        return latestTotalDistanceM;
    }

    public void setLatestTotalDistanceM(Integer latestTotalDistanceM) {
        this.latestTotalDistanceM = latestTotalDistanceM;
    }

    public Integer getLatestTotalDurationMin() {
        return latestTotalDurationMin;
    }

    public void setLatestTotalDurationMin(Integer latestTotalDurationMin) {
        this.latestTotalDurationMin = latestTotalDurationMin;
    }

    public Integer getPlanCount() {
        return planCount;
    }

    public void setPlanCount(Integer planCount) {
        this.planCount = planCount;
    }
}
