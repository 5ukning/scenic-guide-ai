package com.scenic.guide.modules.guide.dto;

/**
 * 变更结果（api.yaml PlanChangeResponse.data）：新计划版本 + 差异摘要。
 */
public class PlanChangeResult {

    /** 新计划详情 */
    private PlanDetail plan;

    /** 差异摘要 */
    private PlanDiff diff;

    public PlanDetail getPlan() {
        return plan;
    }

    public void setPlan(PlanDetail plan) {
        this.plan = plan;
    }

    public PlanDiff getDiff() {
        return diff;
    }

    public void setDiff(PlanDiff diff) {
        this.diff = diff;
    }
}
