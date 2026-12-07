package com.scenic.guide.modules.guide.dto;

/**
 * 附近设施标记（api.yaml PoiDetail.facilities）。
 */
public class FacilityItem {

    /** 节点 ID */
    private Long poiId;

    /** 节点编号 */
    private String nodeCode;

    /** 设施名称 */
    private String name;

    /** 一句话讲解 */
    private String noteLine;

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

    public String getNoteLine() {
        return noteLine;
    }

    public void setNoteLine(String noteLine) {
        this.noteLine = noteLine;
    }
}
