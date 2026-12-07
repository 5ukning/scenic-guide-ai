package com.scenic.guide.modules.guide.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 分队结果（api.yaml TripSplitData）：两条计划 + 汇合信息。
 */
public class TripSplitResult {

    /** 两条计划，groupTag 分别为 A / B */
    private List<PlanDetail> plans;

    private Long meetPoiId;

    private LocalDateTime meetAt;

    public List<PlanDetail> getPlans() {
        return plans;
    }

    public void setPlans(List<PlanDetail> plans) {
        this.plans = plans;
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
