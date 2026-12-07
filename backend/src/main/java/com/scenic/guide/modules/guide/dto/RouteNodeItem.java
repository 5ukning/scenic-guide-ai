package com.scenic.guide.modules.guide.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 竖向路线条上的节点（api.yaml RouteNodeItem）。
 */
public class RouteNodeItem {

    /** 节点编号 */
    private String nodeCode;

    /** 节点名称 */
    private String name;

    /** 海拔（米），未知为 null */
    private BigDecimal elevM;

    /** 状态：DONE/CURRENT/FUTURE */
    private String status;

    /** 预计或实际到达时刻 */
    private LocalDateTime arriveAt;

    /** 距起点累计里程（米） */
    private Integer distanceFromStartM;

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getElevM() {
        return elevM;
    }

    public void setElevM(BigDecimal elevM) {
        this.elevM = elevM;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getArriveAt() {
        return arriveAt;
    }

    public void setArriveAt(LocalDateTime arriveAt) {
        this.arriveAt = arriveAt;
    }

    public Integer getDistanceFromStartM() {
        return distanceFromStartM;
    }

    public void setDistanceFromStartM(Integer distanceFromStartM) {
        this.distanceFromStartM = distanceFromStartM;
    }
}
