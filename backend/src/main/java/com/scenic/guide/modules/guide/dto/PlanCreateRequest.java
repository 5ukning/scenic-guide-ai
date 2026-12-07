package com.scenic.guide.modules.guide.dto;

/**
 * 生成计划 v1 请求（api.yaml PlanCreateRequest）。
 */
public class PlanCreateRequest {

    /** 方案键：SUMMIT/HALF/LEISURE */
    private String optionKey;

    /** 目标节点 ID，可空 */
    private Long targetId;

    /** 出口节点 ID，可空表示原路返回 */
    private Long exitId;

    public String getOptionKey() {
        return optionKey;
    }

    public void setOptionKey(String optionKey) {
        this.optionKey = optionKey;
    }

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
}
