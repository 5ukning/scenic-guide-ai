package com.scenic.guide.modules.guide.dto;

/**
 * 变更预览（api.yaml PlanChangePreview，V-15 变更确认页）：只算不写库。
 *
 * <p>确认页要先展示「改完长什么样」再让用户点确认，
 * 因此 {@code plan.planId} 与 {@code diff.toPlanId} 均为 null。</p>
 */
public class PlanChangePreview {

    /** 候选计划（未落库，planId 为 null） */
    private PlanDetail plan;

    /** 与原计划的差异摘要 */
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
