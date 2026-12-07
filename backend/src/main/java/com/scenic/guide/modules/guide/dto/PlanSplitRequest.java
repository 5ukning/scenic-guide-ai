package com.scenic.guide.modules.guide.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * 分队请求（api.yaml PlanSplitRequest，F6）：生成 groupTag=A/B 两条计划。
 */
public class PlanSplitRequest {

    /** A 队目标节点 ID */
    @NotNull
    private Long targetA;

    /** B 队目标节点 ID */
    @NotNull
    private Long targetB;

    /** 汇合节点 ID */
    @NotNull
    private Long meetPoiId;

    /** 约定汇合时刻 */
    @NotNull
    private LocalDateTime meetAt;

    public Long getTargetA() {
        return targetA;
    }

    public void setTargetA(Long targetA) {
        this.targetA = targetA;
    }

    public Long getTargetB() {
        return targetB;
    }

    public void setTargetB(Long targetB) {
        this.targetB = targetB;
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
}
