package com.scenic.guide.modules.guide.dto;

/**
 * 手动校正请求（api.yaml ProgressUpdateRequest），仅允许前进。
 */
public class ProgressUpdateRequest {

    /** 计划 ID */
    private Long planId;

    /** 校正后的已走里程（米），须 ≥ 当前值 */
    private Integer walkedM;

    /** 校正后的步数绝对值（含 base_steps） */
    private Integer steps;

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public Integer getWalkedM() {
        return walkedM;
    }

    public void setWalkedM(Integer walkedM) {
        this.walkedM = walkedM;
    }

    public Integer getSteps() {
        return steps;
    }

    public void setSteps(Integer steps) {
        this.steps = steps;
    }
}
