package com.scenic.guide.modules.guide.dto;

import java.util.List;

/**
 * 行程详情（api.yaml TripDetail）：摘要 + 版本链。
 */
public class TripDetail extends TripItem {

    /** 版本链，按 version 升序 */
    private List<TripPlanVersion> plans;

    public List<TripPlanVersion> getPlans() {
        return plans;
    }

    public void setPlans(List<TripPlanVersion> plans) {
        this.plans = plans;
    }
}
