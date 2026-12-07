package com.scenic.guide.modules.guide.dto;

/**
 * 变更路线请求（api.yaml PlanChangeRequest）：派生新版本，旧版本置 SUPERSEDED 但不修改。
 */
public class PlanChangeRequest {

    /** 新目标节点 ID；不改目标时不传 */
    private Long targetId;

    /** 新计划出口节点 ID；空表示原路返回 */
    private Long exitId;

    /** 分叉点节点 ID，缺省取 progress 当前节点 */
    private Long branchPoiId;

    /** 变更原因 */
    private String reason;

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

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
