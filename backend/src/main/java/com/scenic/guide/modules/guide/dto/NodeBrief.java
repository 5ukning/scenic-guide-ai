package com.scenic.guide.modules.guide.dto;

/**
 * 节点简要信息（api.yaml NodeBrief），用于差异摘要里的放弃 / 保留节点。
 */
public class NodeBrief {

    /** 节点 ID */
    private Long poiId;

    /** 节点编号 */
    private String nodeCode;

    /** 节点名称 */
    private String name;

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
}
