package com.scenic.guide.modules.guide.dto;

/**
 * 节点打卡请求（api.yaml CheckinRequest）；poiId 与 nodeCode 二选一。
 */
public class CheckinRequest {

    /** 计划 ID；分队后必传 */
    private Long planId;

    /** 到达节点 ID */
    private Long poiId;

    /** 到达节点编号 */
    private String nodeCode;

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public Long getPoiId() {
        return poiId;
    }

    public void setPoiId(Long poiId) {
        this.poiId = poiId;
    }

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }
}
