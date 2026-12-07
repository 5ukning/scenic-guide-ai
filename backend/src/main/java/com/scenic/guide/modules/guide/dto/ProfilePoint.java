package com.scenic.guide.modules.guide.dto;

import java.math.BigDecimal;

/**
 * 剖面图点（api.yaml ProfilePoint）；visited=false 即路过未进。
 */
public class ProfilePoint {

    /** 节点编号 */
    private String nodeCode;

    /** 节点名称 */
    private String name;

    /** 海拔（米），未知为 null */
    private BigDecimal elevM;

    /** 距起点累计里程（米） */
    private Integer cumDistanceM;

    /** 是否实际到达 */
    private Boolean visited;

    /** 到本节点这一段实际用时（分钟），无打卡记录时为 null */
    private Integer segmentMinutes;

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

    public Integer getCumDistanceM() {
        return cumDistanceM;
    }

    public void setCumDistanceM(Integer cumDistanceM) {
        this.cumDistanceM = cumDistanceM;
    }

    public Boolean getVisited() {
        return visited;
    }

    public void setVisited(Boolean visited) {
        this.visited = visited;
    }

    public Integer getSegmentMinutes() {
        return segmentMinutes;
    }

    public void setSegmentMinutes(Integer segmentMinutes) {
        this.segmentMinutes = segmentMinutes;
    }
}
