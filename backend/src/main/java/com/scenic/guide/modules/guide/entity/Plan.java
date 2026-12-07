package com.scenic.guide.modules.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
/**
 * 游览计划版本，对应 plan 表（旧版本永不删除）。
 */
@TableName("plan")
public class Plan {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属行程 */
    private Long tripId;

    /** 版本号 */
    private Integer version;

    /** 派生自哪个版本 */
    private Long basedOnId;

    /** 分叉点节点 */
    private Long branchPoiId;

    /** 目标节点 */
    private Long targetPoiId;

    /** 计划出口节点 */
    private Long exitPoiId;

    /** 方案名 */
    private String name;

    /** 变更原因：USER/BODY/WEATHER/CLOSURE/TIME/SPLIT/RESTORE */
    private String reason;

    /** 状态：ACTIVE/SUPERSEDED/COMPLETED/ABANDONED */
    private String status;

    /** 分队标记：A/B */
    private String groupTag;

    /** 总里程（米） */
    private Integer totalDistanceM;

    /** 累计爬升（米） */
    private Integer totalAscentM;

    /** 预计总耗时（分钟） */
    private Integer totalDurationMin;

    /** 计划出发时刻 */
    private LocalDateTime plannedStartAt;

    /** 预计到达目标时刻 */
    private LocalDateTime etaAt;

    /** 最晚下撤时刻 */
    private LocalDateTime latestRetreatAt;

    /** 分队汇合节点 */
    private Long meetPoiId;

    /** 分队约定汇合时刻 */
    private LocalDateTime meetAt;

    /** 创建时间 */
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Long getBasedOnId() {
        return basedOnId;
    }

    public void setBasedOnId(Long basedOnId) {
        this.basedOnId = basedOnId;
    }

    public Long getBranchPoiId() {
        return branchPoiId;
    }

    public void setBranchPoiId(Long branchPoiId) {
        this.branchPoiId = branchPoiId;
    }

    public Long getTargetPoiId() {
        return targetPoiId;
    }

    public void setTargetPoiId(Long targetPoiId) {
        this.targetPoiId = targetPoiId;
    }

    public Long getExitPoiId() {
        return exitPoiId;
    }

    public void setExitPoiId(Long exitPoiId) {
        this.exitPoiId = exitPoiId;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
