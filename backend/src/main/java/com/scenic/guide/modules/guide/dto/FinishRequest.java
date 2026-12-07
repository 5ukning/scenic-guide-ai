package com.scenic.guide.modules.guide.dto;

/**
 * 结束行程请求（api.yaml FinishRequest）。
 */
public class FinishRequest {

    /** 结束的当前计划 ID */
    private Long planId;

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }
}
