package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 计划版本详情（api.yaml PlanDetail），对应 plan + plan_leg。
 */
public class PlanDetail {

    /** 计划 ID */
    private Long planId;

    /** 行程 ID */
    private Long tripId;

    /** 版本号 */
    private Integer version;

    /** 状态 */
    private String status;

    /** 方案名 */
    private String name;

    /** 变更原因 */
    private String reason;

    /** 目标节点 ID */
    private Long targetId;

    /** 出口节点 ID */
    private Long exitId;

    /** 分叉点节点 ID */
    private Long branchPoiId;

    /** 派生自版本 */
    private Long basedOnId;

    /** 分队标记 */
    private String groupTag;

    /** 汇合节点 ID */
    private Long meetPoiId;

    /** 约定汇合时刻 */
    private LocalDateTime meetAt;

    /** 总里程 */
    private Integer totalDistanceM;

    /** 累计爬升 */
    private Integer totalAscentM;

    /** 预计总耗时 */
    private Integer totalDurationMin;

    /** 计划出发时刻 */
    private LocalDateTime plannedStartAt;

    /** 预计到达时刻 */
    private LocalDateTime etaAt;

    /** 最晚下撤时刻 */
    private LocalDateTime latestRetreatAt;

    /** 分段列表 */
    private List<PlanLegItem> legs;

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public Long getExitId() {
        return exitId;
    }

    public void setExitId(Long exitId) {
        this.exitId = exitId;
    }

    public Long getBranchPoiId() {
        return branchPoiId;
    }

    public void setBranchPoiId(Long branchPoiId) {
        this.branchPoiId = branchPoiId;
    }

    public Long getBasedOnId() {
        return basedOnId;
    }

    public void setBasedOnId(Long basedOnId) {
        this.basedOnId = basedOnId;
    }

    public String getGroupTag() {
        return groupTag;
    }

    public void setGroupTag(String groupTag) {
        this.groupTag = groupTag;
    }

    public Long getMeetPoiId() {
        return meetPoiId;
    }

    public void setMeetPoiId(Long meetPoiId) {
        this.meetPoiId = meetPoiId;
    }

    public LocalDateTime getMeetAt() {
        return meetAt;
    }

    public void setMeetAt(LocalDateTime meetAt) {
        this.meetAt = meetAt;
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

    public LocalDateTime getPlannedStartAt() {
        return plannedStartAt;
    }

    public void setPlannedStartAt(LocalDateTime plannedStartAt) {
        this.plannedStartAt = plannedStartAt;
    }

    public LocalDateTime getEtaAt() {
        return etaAt;
    }

    public void setEtaAt(LocalDateTime etaAt) {
        this.etaAt = etaAt;
    }

    public LocalDateTime getLatestRetreatAt() {
        return latestRetreatAt;
    }

    public void setLatestRetreatAt(LocalDateTime latestRetreatAt) {
        this.latestRetreatAt = latestRetreatAt;
    }

    public List<PlanLegItem> getLegs() {
        return legs;
    }

    public void setLegs(List<PlanLegItem> legs) {
        this.legs = legs;
    }
}
