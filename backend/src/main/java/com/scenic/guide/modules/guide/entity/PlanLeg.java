package com.scenic.guide.modules.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
/**
 * 计划分段，对应 plan_leg 表。
 */
@TableName("plan_leg")
public class PlanLeg {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属计划 */
    private Long planId;

    /** 段序号 */
    private Integer seq;

    /** 段起点节点 */
    private Long fromPoiId;

    /** 段终点节点 */
    private Long toPoiId;

    /** 对应路段 ID */
    private Long edgeId;

    /** 分段里程（米） */
    private Integer distanceM;

    /** 分段爬升（米） */
    private Integer ascentM;

    /** 分段耗时（分钟） */
    private Integer durationMin;

    /** 预计到达该段终点时刻 */
    private LocalDateTime arriveAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }

    public Long getFromPoiId() {
        return fromPoiId;
    }

    public void setFromPoiId(Long fromPoiId) {
        this.fromPoiId = fromPoiId;
    }

    public Long getToPoiId() {
        return toPoiId;
    }

    public void setToPoiId(Long toPoiId) {
        this.toPoiId = toPoiId;
    }

    public Long getEdgeId() {
        return edgeId;
    }

    public void setEdgeId(Long edgeId) {
        this.edgeId = edgeId;
    }

    public Integer getDistanceM() {
        return distanceM;
    }

    public void setDistanceM(Integer distanceM) {
        this.distanceM = distanceM;
    }

    public Integer getAscentM() {
        return ascentM;
    }

    public void setAscentM(Integer ascentM) {
        this.ascentM = ascentM;
    }

    public Integer getDurationMin() {
        return durationMin;
    }

    public void setDurationMin(Integer durationMin) {
        this.durationMin = durationMin;
    }

    public LocalDateTime getArriveAt() {
        return arriveAt;
    }

    public void setArriveAt(LocalDateTime arriveAt) {
        this.arriveAt = arriveAt;
    }
}
