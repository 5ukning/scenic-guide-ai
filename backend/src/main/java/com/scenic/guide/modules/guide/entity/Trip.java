package com.scenic.guide.modules.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
/**
 * 一次游览，对应 trip 表。
 */
@TableName("trip")
public class Trip {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 游客 ID */
    private Long visitorId;

    /** 锚定入口节点 ID */
    private Long entryPoiId;

    /** 开始时间 */
    private LocalDateTime startAt;

    /** 结束时间 */
    private LocalDateTime endAt;

    /** 状态：ACTIVE/FINISHED/ABANDONED */
    private String state;

    /** 路线变更次数 */
    private Integer changeCount;

    /** 已弹决策卡次数 */
    private Integer decisionCount;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
