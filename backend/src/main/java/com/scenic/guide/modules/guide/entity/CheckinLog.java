package com.scenic.guide.modules.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 打卡日志，对应 checkin_log 表（T-V2-11）。
 *
 * <p>只为一件事存在：记住每个节点「几点到的」。progress 只有累计里程与最近一次更新时间，
 * 没有逐站时刻就无法给出成绩单里真实的逐段用时。</p>
 */
@TableName("checkin_log")
public class CheckinLog {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 行程 ID */
    private Long tripId;

    /** 计划 ID */
    private Long planId;

    /** 节点 ID */
    private Long poiId;

    /** 节点编号（快照） */
    private String nodeCode;

    /** 来源：CHECKIN 打卡 / ADJUST 校正补齐 */
    private String source;

    /** 到达时刻 */
    private LocalDateTime checkedAt;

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

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public Long getPoiId() {
        return poiId;
    }

    public void setPoiId(Long poiId) {
        this.poiId = poiId;
    }

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(LocalDateTime checkedAt) {
        this.checkedAt = checkedAt;
    }
}
