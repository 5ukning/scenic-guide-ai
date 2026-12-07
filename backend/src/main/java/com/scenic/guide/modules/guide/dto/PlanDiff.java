package com.scenic.guide.modules.guide.dto;

import java.util.List;

/**
 * 版本差异摘要（api.yaml PlanDiff，F5）：只描述增减，不含确认动作。
 */
public class PlanDiff {

    /** 对照的旧计划 ID */
    private Long fromPlanId;

    /** 新计划 ID */
    private Long toPlanId;

    /** 里程增减（米），新 − 旧 */
    private Integer distanceDeltaM;

    /** 耗时增减（分钟） */
    private Integer durationDeltaMin;

    /** 爬升增减（米） */
    private Integer ascentDeltaM;

    /** 放弃节点 */
    private List<NodeBrief> droppedNodes;

    /** 保留节点 */
    private List<NodeBrief> keptNodes;

    /** 出口是否变化（含「原路返回 ↔ 指定出口」的切换） */
    private Boolean exitChanged;

    public Long getFromPlanId() {
        return fromPlanId;
    }

    public void setFromPlanId(Long fromPlanId) {
        this.fromPlanId = fromPlanId;
    }

    public Long getToPlanId() {
        return toPlanId;
    }

    public void setToPlanId(Long toPlanId) {
        this.toPlanId = toPlanId;
    }

    public Integer getDistanceDeltaM() {
        return distanceDeltaM;
    }

    public void setDistanceDeltaM(Integer distanceDeltaM) {
        this.distanceDeltaM = distanceDeltaM;
    }

    public Integer getDurationDeltaMin() {
        return durationDeltaMin;
    }

    public void setDurationDeltaMin(Integer durationDeltaMin) {
        this.durationDeltaMin = durationDeltaMin;
    }

    public Integer getAscentDeltaM() {
        return ascentDeltaM;
    }

    public void setAscentDeltaM(Integer ascentDeltaM) {
        this.ascentDeltaM = ascentDeltaM;
    }

    public List<NodeBrief> getDroppedNodes() {
        return droppedNodes;
    }

    public void setDroppedNodes(List<NodeBrief> droppedNodes) {
        this.droppedNodes = droppedNodes;
    }

    public List<NodeBrief> getKeptNodes() {
        return keptNodes;
    }

    public void setKeptNodes(List<NodeBrief> keptNodes) {
        this.keptNodes = keptNodes;
    }

    public Boolean getExitChanged() {
        return exitChanged;
    }

    public void setExitChanged(Boolean exitChanged) {
        this.exitChanged = exitChanged;
    }
}
