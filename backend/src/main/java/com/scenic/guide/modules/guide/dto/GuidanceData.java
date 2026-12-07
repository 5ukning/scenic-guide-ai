package com.scenic.guide.modules.guide.dto;

import java.util.List;

/**
 * 行进主屏返回体（api.yaml GuidanceData，F3）。
 */
public class GuidanceData {

    /** 行程 ID */
    private Long tripId;

    /** 当前查看的计划 ID */
    private Long planId;

    /** 数据条 */
    private DataBar dataBar;

    /** 路线条节点序列 */
    private List<RouteNodeItem> nodes;

    /** 当前可用操作 */
    private List<GuidanceAction> actions;

    /** 当前是否仍可下撤 */
    private Boolean retreatAvailable;

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public DataBar getDataBar() {
        return dataBar;
    }

    public void setDataBar(DataBar dataBar) {
        this.dataBar = dataBar;
    }

    public List<RouteNodeItem> getNodes() {
        return nodes;
    }

    public void setNodes(List<RouteNodeItem> nodes) {
        this.nodes = nodes;
    }

    public List<GuidanceAction> getActions() {
        return actions;
    }

    public void setActions(List<GuidanceAction> actions) {
        this.actions = actions;
    }

    public Boolean getRetreatAvailable() {
        return retreatAvailable;
    }

    public void setRetreatAvailable(Boolean retreatAvailable) {
        this.retreatAvailable = retreatAvailable;
    }
}
