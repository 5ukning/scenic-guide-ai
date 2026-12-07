package com.scenic.guide.modules.guide.dto;

/**
 * 最近下撤点（api.yaml HelpData.nearestExit）：从当前节点在图上的最短路径算出。
 */
public class HelpExit {

    private Long poiId;

    private String nodeCode;

    private String name;

    /** 到下撤点的最短距离（米） */
    private Integer distanceM;

    /** 到下撤点的预计耗时（分钟，下行按 0.85 折算） */
    private Integer durationMin;

    /** 行进方向描述，如「沿原路折返，向 E1 北大门牌坊方向」 */
    private String direction;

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getDistanceM() {
        return distanceM;
    }

    public void setDistanceM(Integer distanceM) {
        this.distanceM = distanceM;
    }

    public Integer getDurationMin() {
        return durationMin;
    }

    public void setDurationMin(Integer durationMin) {
        this.durationMin = durationMin;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }
}
